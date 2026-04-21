/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,jsx}"],
  theme: {
    extend: {
      colors: {
        night: "#0A0B12",
        charcoal: "#151826",
        "mehndi-gold": "#C9A227",
        "mehndi-pink": "#F05CA4",
        "mehndi-rose": "#F98BBE",
        "mehndi-ink": "#D8C6AE"
      },
      boxShadow: {
        glow: "0 0 0 1px rgba(249, 139, 190, 0.25), 0 14px 45px rgba(201, 162, 39, 0.18)"
      },
      backgroundImage: {
        "mehndi-radial":
          "radial-gradient(circle at 15% 20%, rgba(240, 92, 164, 0.24), transparent 42%), radial-gradient(circle at 85% 0%, rgba(201, 162, 39, 0.2), transparent 36%), linear-gradient(145deg, #0A0B12 0%, #121423 45%, #151826 100%)"
      }
    }
  },
  plugins: []
};
