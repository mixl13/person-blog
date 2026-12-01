/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{vue,js}'],
  theme: {
    extend: {
      colors: {
        bgMain: '#ffffff',
        brand: '#3b82f6',
        accent: '#06b6d4',
        ink: '#0f172a',
      },
      boxShadow: {
        card: '0 2px 12px rgba(15, 23, 42, 0.05)',
        cardLift: '0 12px 32px rgba(59, 130, 246, 0.12)',
      },
      fontFamily: {
        display: ['"LXGW WenKai"', '"LXGW WenKai Screen"', '"Kaiti SC"', 'STKaiti', 'KaiTi', 'serif'],
        sans: ['"Noto Sans SC"', '"PingFang SC"', '"Microsoft YaHei"', 'sans-serif'],
      },
      animation: {
        'float-slow': 'float 8s ease-in-out infinite',
        'float-slower': 'float 12s ease-in-out infinite',
        'fade-up': 'fadeUp 0.7s ease both',
      },
      keyframes: {
        float: {
          '0%, 100%': { transform: 'translateY(0)' },
          '50%': { transform: 'translateY(-8px)' },
        },
        fadeUp: {
          from: { opacity: '0', transform: 'translateY(18px)' },
          to: { opacity: '1', transform: 'translateY(0)' },
        },
      },
    },
  },
  plugins: [],
}
