/** @type {import('tailwindcss').Config} */
module.exports = {
  content: [
    "./src/pages/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/components/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/app/**/*.{js,ts,jsx,tsx,mdx}",
  ],
  theme: {
    extend: {
      colors: {
        background: "#090D16",
        surface: "#111827",
        card: "#161F30",
        primary: {
          DEFAULT: "#6366F1",
          hover: "#4F46E5",
        },
      },
      keyframes: {
        laser: {
          "0%, 100%": { top: "5%" },
          "50%": { top: "90%" },
        },
      },
      animation: {
        laser: "laser 2.2s ease-in-out infinite",
      },
    },
  },
  plugins: [],
};
