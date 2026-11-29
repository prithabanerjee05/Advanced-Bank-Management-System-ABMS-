/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        navy: {
          950: '#070b14', // Main background: Deep near-black
          900: '#0b1329', // Sidebar: Dark navy
          850: '#0e1733',
          800: '#111e3f', // Dashboard cards
          700: '#1b2a52', // Borders & hover
          600: '#2b3f73',
        },
        icy: {
          50: '#f8fafc',
          100: '#f0fdfa',
          200: '#e0f2fe',
          300: '#bae6fd',
          400: '#7dd3fc',
          500: '#38bdf8',
          bg: '#f0f4f8',      // Soft icy-blue background
          surface: '#ffffff', // Clean white translucent
          card: 'rgba(255, 255, 255, 0.85)',
          border: 'rgba(224, 242, 254, 0.8)',
          text: '#0f172a',
          muted: '#64748b',
        },
        accent: {
          blue: '#2563eb',   // Electric blue primary
          hover: '#3b82f6',
          teal: '#0d9488',   // Secondary accent
          tealHover: '#14b8a6',
          cyan: '#06b6d4',
          sky: '#0284c7',
        },
        status: {
          green: '#10b981', // Positive
          amber: '#f59e0b', // Warning / Quarantined
          red: '#ef4444',   // Failed / Suspended
        }
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', 'sans-serif'],
      },
      boxShadow: {
        card: '0 4px 20px -2px rgba(0, 0, 0, 0.4)',
        glow: '0 0 20px -5px rgba(37, 99, 235, 0.3)',
        'icy-card': '0 10px 30px -5px rgba(186, 230, 253, 0.4), 0 4px 12px -2px rgba(14, 165, 233, 0.12)',
        'icy-hover': '0 20px 40px -10px rgba(56, 189, 248, 0.28), 0 8px 16px -4px rgba(14, 165, 233, 0.16)',
        'icy-glow': '0 0 25px -4px rgba(14, 165, 233, 0.35)',
      }
    },
  },
  plugins: [],
}
