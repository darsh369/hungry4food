/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ['./src/**/*.{js,jsx}'],
  // Tailwind's CSS reset breaks Ant Design buttons, so it is turned off.
  corePlugins: { preflight: false },
  theme: {
    extend: {
      fontFamily: { poppins: ['Poppins', 'sans-serif'] },
      colors: { brand: { DEFAULT: '#BC2A4D', dark: '#9a1f3d', light: '#fbe9ee' } },
    },
  },
  plugins: [],
};
