// 生成设备通信模拟平台所需的 SVG 图标（任务书“设备通信模拟素材.zip”未随附，按图标规范绘制）
const fs = require('fs');
const path = require('path');

const outDir = path.join(__dirname, '..', 'public', 'img');
fs.mkdirSync(outDir, { recursive: true });

const shapes = {
    connect: `
        <circle cx="32" cy="32" r="16" fill="none" stroke="#fff" stroke-width="5"/>
        <path d="M24 33 L30 39 L42 26" fill="none" stroke="#fff" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>`,
    disconnect: `
        <circle cx="32" cy="32" r="16" fill="none" stroke="#fff" stroke-width="5"/>
        <path d="M23 32 L41 32" stroke="#fff" stroke-width="5" stroke-linecap="round"/>`,
    td_connect: `
        <path d="M32 10 L32 52 M14 22 L50 22 M20 22 L32 10 L44 22 M12 54 L52 54" fill="none" stroke="#fff" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>
        <path d="M26 32 L38 32 L38 42 L26 42 Z M32 22 L32 32" fill="none" stroke="#fff" stroke-width="4"/>`,
    td_disconnect: `
        <path d="M32 10 L32 52 M14 22 L50 22 M20 22 L32 10 L44 22 M12 54 L52 54" fill="none" stroke="#fff" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>
        <path d="M26 32 L38 32 M32 30 L32 42" stroke="#fff" stroke-width="4" stroke-linecap="round"/>`,
    sjj_connect: `
        <rect x="18" y="12" width="28" height="40" rx="3" fill="none" stroke="#fff" stroke-width="4"/>
        <path d="M18 24 L46 24 M18 36 L46 36 M32 12 L32 52 M24 26 L24 34 M40 26 L40 34" stroke="#fff" stroke-width="3"/>
        <path d="M14 55 L50 55" stroke="#fff" stroke-width="4" stroke-linecap="round"/>`,
    sjj_disconnect: `
        <rect x="18" y="12" width="28" height="40" rx="3" fill="none" stroke="#fff" stroke-width="4"/>
        <path d="M18 24 L46 24 M18 36 L46 36 M32 12 L32 52" stroke="#fff" stroke-width="3"/>
        <path d="M18 18 L46 46 M46 18 L18 46" stroke="#fff" stroke-width="4" stroke-linecap="round"/>`,
    gzm_connect: `
        <path d="M18 54 L18 12 M46 54 L46 12 M18 22 L46 22 M18 34 L46 34 M18 46 L46 46" fill="none" stroke="#fff" stroke-width="4" stroke-linecap="round"/>
        <path d="M18 12 L46 34 M46 12 L18 34" stroke="#fff" stroke-width="3"/>`,
    gzm_disconnect: `
        <path d="M18 54 L18 12 M46 54 L46 12 M18 22 L46 22 M18 34 L46 34 M18 46 L46 46" fill="none" stroke="#fff" stroke-width="4" stroke-linecap="round"/>
        <path d="M22 22 L42 46 M42 22 L22 46" stroke="#fff" stroke-width="4" stroke-linecap="round"/>`,
    sjk_connect: `
        <path d="M10 22 L32 12 L54 22 L54 52 L10 52 Z" fill="none" stroke="#fff" stroke-width="4" stroke-linejoin="round"/>
        <path d="M18 30 L46 30 L42 44 L22 44 Z" fill="none" stroke="#fff" stroke-width="3"/>
        <path d="M32 22 L32 52" stroke="#fff" stroke-width="3" stroke-dasharray="4 3"/>`,
    sjk_disconnect: `
        <path d="M10 22 L32 12 L54 22 L54 52 L10 52 Z" fill="none" stroke="#fff" stroke-width="4" stroke-linejoin="round"/>
        <path d="M18 30 L46 30 L42 44 L22 44 Z" fill="none" stroke="#fff" stroke-width="3"/>
        <path d="M16 24 L48 48 M48 24 L16 48" stroke="#fff" stroke-width="4" stroke-linecap="round"/>`,
    hj_connect: `
        <path d="M10 46 L24 28 L34 38 L42 26 L54 46 Z" fill="none" stroke="#fff" stroke-width="4" stroke-linejoin="round"/>
        <circle cx="46" cy="16" r="6" fill="none" stroke="#fff" stroke-width="3"/>
        <path d="M18 54 L46 54" stroke="#fff" stroke-width="4" stroke-linecap="round"/>`,
    hj_disconnect: `
        <path d="M10 46 L24 28 L34 38 L42 26 L54 46 Z" fill="none" stroke="#fff" stroke-width="4" stroke-linejoin="round"/>
        <circle cx="46" cy="16" r="6" fill="none" stroke="#fff" stroke-width="3"/>
        <path d="M14 14 L50 50 M50 14 L14 50" stroke="#fff" stroke-width="4" stroke-linecap="round"/>`,
    pl_connect: `
        <path d="M32 8 C32 8 14 30 14 42 a18 18 0 0 0 36 0 C50 30 32 8 32 8 Z" fill="none" stroke="#fff" stroke-width="4"/>
        <path d="M32 28 C32 28 22 40 22 46 a10 10 0 0 0 20 0 C42 40 32 28 32 28 Z" fill="#fff" fill-opacity="0.85"/>`,
    pl_disconnect: `
        <path d="M32 8 C32 8 14 30 14 42 a18 18 0 0 0 36 0 C50 30 32 8 32 8 Z" fill="none" stroke="#fff" stroke-width="4"/>
        <path d="M18 12 L46 50 M46 12 L18 50" stroke="#fff" stroke-width="4" stroke-linecap="round"/>`
};

for (const [name, body] of Object.entries(shapes)) {
    const connected = name.endsWith('_connect') || name === 'connect';
    const fill = connected ? '#48bb78' : '#a0aec0';
    const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64" viewBox="0 0 64 64">
  <rect x="2" y="2" width="60" height="60" rx="14" fill="${fill}"/>
  ${body.trim()}
</svg>
`;
    fs.writeFileSync(path.join(outDir, `${name}.svg`), svg, 'utf8');
}
console.log(`已生成 ${Object.keys(shapes).length} 个 SVG 图标 -> ${outDir}`);