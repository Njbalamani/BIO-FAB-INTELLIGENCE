/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        brand: {
          50: '#eef7f4',
          100: '#d5ebe3',
          200: '#aed8c9',
          300: '#7dbca8',
          400: '#4f9d85',
          500: '#2f8169',
          600: '#216853',
          700: '#1b5343',
          800: '#174237',
          900: '#14372f',
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', 'sans-serif'],
      },
    },
  },
  plugins: [],
};
