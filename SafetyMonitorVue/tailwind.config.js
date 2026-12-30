/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{vue,js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        brand: {
          50: '#eef4fb',
          100: '#d8e6f6',
          500: '#2e4364',
          600: '#253754',
          700: '#1c2c45'
        }
      }
    }
  },
  plugins: []
}