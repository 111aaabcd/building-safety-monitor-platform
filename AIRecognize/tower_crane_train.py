# -*- coding: utf-8 -*-
"""任务 2-1：CNN + BiLSTM + Attention 塔吊安全状态预测模型训练。

用法：
  python tower_crane_train.py --data tower_crane_data.csv
  python tower_crane_train.py --data tower_crane_data.csv --check-data   # 仅检查数据/序列化，不需要 TensorFlow

数据要求：
  CSV 至少包含列：weight, amplitude, obliguity, windSpeed, moment, height, rotation, 安全状态
  安全状态取值：安全 / 预警 / 危险（兼容 正常→安全、报警→危险）
标签编码固定为：0=安全，1=预警，2=危险，与类别权重 {0:1.0, 1:4.0, 2:8.0} 和 danger_class=2 对齐。
"""
import argparse
import os

import numpy as np
import pandas as pd
from sklearn.metrics import classification_report, recall_score
from sklearn.preprocessing import LabelEncoder, StandardScaler

SEED = 42
FEATURE_COLUMNS = ["weight", "amplitude", "obliguity", "windSpeed", "moment", "height", "rotation"]
LABEL_COLUMN = "安全状态"
LABEL_ORDER = ["安全", "预警", "危险"]  # 0=安全, 1=预警, 2=危险
ALIAS_MAP = {"正常": "安全", "报警": "危险"}


def set_global_seed(seed=SEED):
    np.random.seed(seed)


def load_training_data(csv_path):
    """读取 CSV、规范列名、清洗数值并固定顺序编码安全状态。"""
    if not os.path.isfile(csv_path):
        raise FileNotFoundError("找不到训练数据文件: %s（请从课程资料下载 tower_crane_data.csv）" % csv_path)
    df = pd.read_csv(csv_path)
    df.columns = [str(c).strip() for c in df.columns]
    # 兼容课程资料中可能出现的正确拼写 obliquity
    if "obliguity" not in df.columns and "obliquity" in df.columns:
        df = df.rename(columns={"obliquity": "obliguity"})

    missing = [c for c in FEATURE_COLUMNS + [LABEL_COLUMN] if c not in df.columns]
    if missing:
        raise ValueError("CSV 缺少必需列: %s；实际列: %s" % (missing, list(df.columns)))

    for col in FEATURE_COLUMNS:
        df[col] = pd.to_numeric(df[col], errors="coerce")
    df[LABEL_COLUMN] = df[LABEL_COLUMN].astype(str).str.strip().replace(ALIAS_MAP)
    before = len(df)
    df = df.dropna(subset=FEATURE_COLUMNS + [LABEL_COLUMN]).reset_index(drop=True)
    if len(df) < before:
        print("已丢弃含空值/非数值的行: %d 行" % (before - len(df)))
    if df.empty:
        raise ValueError("清洗后没有可用数据")

    unknown = sorted(set(df[LABEL_COLUMN].unique()) - set(LABEL_ORDER))
    if unknown:
        raise ValueError("发现未知安全状态: %s，仅支持 %s" % (unknown, LABEL_ORDER))

    # 使用 LabelEncoder 并按任务约定顺序保存类别；transform 用显式映射，避免中文按字符排序错位
    le = LabelEncoder()
    le.fit(LABEL_ORDER)
    le.classes_ = np.asarray(LABEL_ORDER, dtype=object)
    label_to_code = {label: idx for idx, label in enumerate(LABEL_ORDER)}
    df["安全状态编码"] = df[LABEL_COLUMN].map(label_to_code).astype(int)
    print("类别编码映射:", dict(zip([str(c) for c in le.classes_], range(len(le.classes_)))))
    print("安全状态分布:", df[LABEL_COLUMN].value_counts().to_dict())
    return df, le


def create_enhanced_sequences(data, seq_length=20, noise_level=0.03, save_scaler_path=None):
    """生成带噪声增强的时序数据，增加危险样本的特征区分度。"""
    features = data[FEATURE_COLUMNS].values.astype(np.float64)
    scaler = StandardScaler()
    scaled_features = scaler.fit_transform(features)
    if save_scaler_path:
        np.save(save_scaler_path, {"mean": scaler.mean_, "scale": scaler.scale_})

    rng = np.random.RandomState(SEED)
    labels = data["安全状态编码"].values
    X, y = [], []
    for i in range(len(scaled_features) - seq_length):
        seq = scaled_features[i:i + seq_length].copy()
        current_label = int(labels[i + seq_length])
        if current_label == 2:  # 危险类增加更多噪声
            level = max(noise_level, 0.05)
            noise = rng.normal(0, level, seq.shape)
            seq = np.clip(seq + noise, -3, 3)
        elif rng.rand() < 0.5:  # 其他类别随机加噪
            noise = rng.normal(0, noise_level, seq.shape)
            seq = np.clip(seq + noise, -3, 3)
        X.append(seq)
        y.append(current_label)

    return np.asarray(X, dtype=np.float32), np.asarray(y, dtype=np.int64).flatten()


def get_fixed_weights():
    """固定类别权重：0=安全 1.0，1=预警 4.0，2=危险 8.0。"""
    return {0: 1.0, 1: 4.0, 2: 8.0}


def build_attention_model(input_shape, num_classes):
    """构建 CNN + BiLSTM + Attention 混合模型（函数内导入 TensorFlow，便于 --check-data 无 TF 运行）。"""
    import tensorflow as tf
    from tensorflow.keras.layers import (
        Attention, BatchNormalization, Bidirectional, Concatenate, Conv1D,
        Dense, Dropout, Input, LSTM, Masking, MaxPooling1D,
    )
    from tensorflow.keras.models import Model

    def weighted_focal_loss(y_true, y_pred):
        # 危险类 0.5，预警类 0.4，安全类 0.1
        alpha = tf.where(
            tf.equal(y_true, 2),
            0.5,
            tf.where(tf.equal(y_true, 1), 0.4, 0.1),
        )
        gamma = 2.0
        ce_loss = tf.keras.losses.sparse_categorical_crossentropy(y_true, y_pred)
        pt = tf.exp(-ce_loss)
        return tf.reduce_mean(alpha * tf.pow(1 - pt, gamma) * ce_loss)

    inputs = Input(shape=input_shape)
    x = Masking(mask_value=-100.0)(inputs)

    # 局部特征提取
    x = Conv1D(64, kernel_size=3, activation="relu", padding="same")(x)
    x = BatchNormalization()(x)
    x = Conv1D(128, kernel_size=5, activation="relu", padding="same")(x)
    x = MaxPooling1D(pool_size=2)(x)

    # 时序依赖建模
    lstm_out = Bidirectional(LSTM(192, return_sequences=True))(x)

    # 注意力机制
    query = Dense(96)(lstm_out)
    value = Dense(96)(lstm_out)
    attention = Attention()([query, value])
    x = Concatenate(axis=-1)([lstm_out, attention])

    # 高级特征整合
    x = Bidirectional(LSTM(96, dropout=0.2, recurrent_dropout=0.2))(x)
    x = BatchNormalization()(x)
    x = Dense(128, activation="relu", kernel_regularizer="l2")(x)
    x = Dropout(0.4)(x)
    outputs = Dense(num_classes, activation="softmax")(x)

    model = Model(inputs=inputs, outputs=outputs)
    model.compile(
        optimizer=tf.keras.optimizers.Nadam(learning_rate=0.0005),
        loss=weighted_focal_loss,
        metrics=["accuracy"],
    )
    return model


def train_enhanced_model(csv_path, output_dir=".", seq_length=20, noise_level=0.03,
                         epochs=30, batch_size=256):
    """完整训练流程，优化危险类识别。"""
    import tensorflow as tf
    from tensorflow.keras.callbacks import Callback, EarlyStopping, ReduceLROnPlateau

    set_global_seed(SEED)
    tf.random.set_seed(SEED)
    os.makedirs(output_dir, exist_ok=True)

    df, le = load_training_data(csv_path)
    scaler_path = os.path.join(output_dir, "scaler_params.npy")
    X, y = create_enhanced_sequences(df, seq_length=seq_length, noise_level=noise_level,
                                     save_scaler_path=scaler_path)
    print("输入数据形状:", X.shape, "标签形状:", y.shape)
    if len(X) < 50:
        raise ValueError("可用序列过少（%d 条），请提供更多塔吊运行数据" % len(X))

    split_idx = int(len(X) * 0.8)
    X_train, X_val = X[:split_idx], X[split_idx:]
    y_train, y_val = y[:split_idx], y[split_idx:]
    print("训练集/验证集:", X_train.shape, X_val.shape)

    class_weights = get_fixed_weights()
    print("\n类别权重分配:", class_weights)

    model = build_attention_model(
        input_shape=(seq_length, X_train.shape[2]),
        num_classes=len(le.classes_),
    )
    model.summary()

    class DangerFocusCallback(Callback):
        """危险类重点监控回调：写入 val_danger_recall 并支持 EarlyStopping 监控。"""

        def __init__(self, val_data, danger_class=2, min_recall=0.2):
            super(DangerFocusCallback, self).__init__()
            self.X_val, self.y_val = val_data
            self.danger_class = danger_class
            self.min_recall = min_recall

        def on_epoch_end(self, epoch, logs=None):
            logs = logs if logs is not None else {}
            y_pred = np.argmax(self.model.predict(self.X_val, verbose=0), axis=1)
            recall = recall_score(
                self.y_val, y_pred, labels=[self.danger_class],
                average=None, zero_division=0,
            )[0]
            recall = float(recall) if np.isfinite(recall) else 0.0
            # 关键修复：写入 logs，后面的 EarlyStopping(monitor='val_danger_recall') 才能读取
            logs["val_danger_recall"] = recall
            print(" - val_danger_recall: %.4f" % recall)

            if recall < self.min_recall and epoch > 5:
                current_lr = float(tf.keras.backend.get_value(self.model.optimizer.learning_rate))
                new_lr = current_lr * 0.7
                tf.keras.backend.set_value(self.model.optimizer.learning_rate, new_lr)
                print("  危险类召回率过低，调整学习率至: %.6f" % new_lr)

    # 注意回调顺序：先计算并写入 val_danger_recall，再执行 EarlyStopping
    history = model.fit(
        X_train, y_train,
        epochs=epochs,
        batch_size=batch_size,
        validation_data=(X_val, y_val),
        class_weight=class_weights,
        callbacks=[
            DangerFocusCallback(val_data=(X_val, y_val), danger_class=2),
            EarlyStopping(monitor="val_danger_recall", mode="max", patience=15, restore_best_weights=True),
            ReduceLROnPlateau(monitor="val_loss", factor=0.5, patience=5, verbose=1),
        ],
        verbose=2,
    )

    y_pred = np.argmax(model.predict(X_val, verbose=0), axis=1)
    print("\n测试集详细评估:")
    print(classification_report(y_val, y_pred, labels=[0, 1, 2],
                                target_names=[str(c) for c in le.classes_], zero_division=0))

    model_path = os.path.join(output_dir, "enhanced_crane_model_v4.h5")
    label_path = os.path.join(output_dir, "label_classes.npy")
    model.save(model_path)
    np.save(label_path, np.asarray([str(c) for c in le.classes_], dtype=object), allow_pickle=True)
    print("\n模型已保存为 %s" % model_path)
    print("标准化参数已保存为 %s" % scaler_path)
    print("类别映射已保存为 %s" % label_path)
    return model, history


def check_data(csv_path, seq_length=20, noise_level=0.03):
    """仅做数据读取与序列化检查（不依赖 TensorFlow）。"""
    set_global_seed(SEED)
    df, le = load_training_data(csv_path)
    X, y = create_enhanced_sequences(df, seq_length=seq_length, noise_level=noise_level)
    print("输入数据形状:", X.shape, "标签形状:", y.shape)
    print("编码后类别:", dict(zip([str(c) for c in le.classes_], range(len(le.classes_)))))
    counts = {int(c): int((y == c).sum()) for c in range(len(le.classes_))}
    print("序列标签分布:", counts)
    split_idx = int(len(X) * 0.8)
    print("训练集/验证集:", X[:split_idx].shape, X[split_idx:].shape)
    return X, y


def parse_args():
    parser = argparse.ArgumentParser(description="训练 CNN+BiLSTM+Attention 塔吊安全预测模型")
    parser.add_argument("--data", default="tower_crane_data.csv", help="训练 CSV 路径")
    parser.add_argument("--output-dir", default=".", help="模型/标准化参数/标签映射输出目录")
    parser.add_argument("--seq-length", type=int, default=20, help="输入序列长度")
    parser.add_argument("--noise", type=float, default=0.03, help="序列噪声水平")
    parser.add_argument("--epochs", type=int, default=30, help="训练轮次")
    parser.add_argument("--batch-size", type=int, default=256, help="批次大小")
    parser.add_argument("--check-data", action="store_true", help="只检查数据与序列化，不训练")
    return parser.parse_args()


if __name__ == "__main__":
    args = parse_args()
    if args.check_data:
        check_data(args.data, seq_length=args.seq_length, noise_level=args.noise)
    else:
        train_enhanced_model(
            args.data,
            output_dir=args.output_dir,
            seq_length=args.seq_length,
            noise_level=args.noise,
            epochs=args.epochs,
            batch_size=args.batch_size,
        )