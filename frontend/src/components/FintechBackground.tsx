import React, { useEffect, useRef } from 'react';

interface Particle {
  x: number;
  y: number;
  vx: number;
  vy: number;
  radius: number;
  color: string;
  alpha: number;
}

interface MarketBadge {
  id: number;
  text: string;
  subtext?: string;
  isPositive?: boolean;
  top: string;
  left: string;
  speed: string; // duration in seconds
  delay: string;
}

interface FloatingRupee {
  id: number;
  size: number;
  top: string;
  left: string;
  duration: string;
  delay: string;
  opacity: number;
}

export const FintechBackground: React.FC = () => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  // Decorative market metric tags (Lakhs, percentages, stock tickers)
  const marketBadges: MarketBadge[] = [
    { id: 1, text: '₹1,25,000', subtext: 'Deposit Cleared', isPositive: true, top: '14%', left: '10%', speed: '16s', delay: '0s' },
    { id: 2, text: '+2.45%', subtext: 'NIFTY 50', isPositive: true, top: '24%', left: '80%', speed: '20s', delay: '1s' },
    { id: 3, text: '▲ 1.82%', subtext: 'SENSEX', isPositive: true, top: '64%', left: '82%', speed: '22s', delay: '2s' },
    { id: 4, text: '-0.65%', subtext: 'BANK NIFTY', isPositive: false, top: '78%', left: '12%', speed: '18s', delay: '3s' },
    { id: 5, text: '₹5,00,000', subtext: 'RTGS Reserve', isPositive: true, top: '86%', left: '40%', speed: '19s', delay: '4s' },
    { id: 6, text: 'ISO-20022', subtext: 'Active Session', isPositive: true, top: '8%', left: '68%', speed: '24s', delay: '5s' },
  ];

  // Naturally floating ₹ currency symbols
  const floatingRupees: FloatingRupee[] = [
    { id: 1, size: 36, top: '18%', left: '22%', duration: '12s', delay: '0s', opacity: 0.35 },
    { id: 2, size: 48, top: '38%', left: '86%', duration: '16s', delay: '1.5s', opacity: 0.28 },
    { id: 3, size: 28, top: '58%', left: '15%', duration: '14s', delay: '3s', opacity: 0.32 },
    { id: 4, size: 44, top: '76%', left: '74%', duration: '18s', delay: '0.8s', opacity: 0.30 },
    { id: 5, size: 64, top: '12%', left: '48%', duration: '20s', delay: '2.5s', opacity: 0.22 },
    { id: 6, size: 32, top: '44%', left: '8%', duration: '13s', delay: '4s', opacity: 0.34 },
    { id: 7, size: 52, top: '84%', left: '26%', duration: '17s', delay: '2s', opacity: 0.25 },
    { id: 8, size: 40, top: '28%', left: '92%', duration: '15s', delay: '3.5s', opacity: 0.30 },
  ];

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    // Check prefers-reduced-motion
    const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    let animationFrameId: number;
    let width = (canvas.width = window.innerWidth);
    let height = (canvas.height = window.innerHeight);

    const handleResize = () => {
      if (!canvas) return;
      width = canvas.width = window.innerWidth;
      height = canvas.height = window.innerHeight;
    };

    window.addEventListener('resize', handleResize);

    // Particle pool: varied sizes, electric blue & teal
    const particleCount = width < 768 ? 25 : 45;
    const particles: Particle[] = [];
    const colors = ['#2563eb', '#38bdf8', '#0d9488', '#14b8a6'];

    for (let i = 0; i < particleCount; i++) {
      particles.push({
        x: Math.random() * width,
        y: Math.random() * height,
        vx: (Math.random() - 0.5) * 0.35,
        vy: (Math.random() - 0.5) * 0.35,
        radius: Math.random() * 2 + 1,
        color: colors[Math.floor(Math.random() * colors.length)],
        alpha: Math.random() * 0.45 + 0.2,
      });
    }

    const render = () => {
      ctx.clearRect(0, 0, width, height);

      // Render particle connections
      const maxDistance = width < 768 ? 85 : 120;
      for (let i = 0; i < particles.length; i++) {
        for (let j = i + 1; j < particles.length; j++) {
          const dx = particles[i].x - particles[j].x;
          const dy = particles[i].y - particles[j].y;
          const dist = Math.sqrt(dx * dx + dy * dy);

          if (dist < maxDistance) {
            const lineAlpha = (1 - dist / maxDistance) * 0.15;
            ctx.strokeStyle = `rgba(37, 99, 235, ${lineAlpha})`;
            ctx.lineWidth = 0.8;
            ctx.beginPath();
            ctx.moveTo(particles[i].x, particles[i].y);
            ctx.lineTo(particles[j].x, particles[j].y);
            ctx.stroke();
          }
        }
      }

      // Draw and update particles
      for (const p of particles) {
        ctx.save();
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.radius, 0, Math.PI * 2);
        ctx.fillStyle = p.color;
        ctx.globalAlpha = p.alpha;
        ctx.shadowColor = p.color;
        ctx.shadowBlur = 6;
        ctx.fill();
        ctx.restore();

        if (!prefersReducedMotion) {
          p.x += p.vx;
          p.y += p.vy;

          if (p.x < 0) p.x = width;
          else if (p.x > width) p.x = 0;

          if (p.y < 0) p.y = height;
          else if (p.y > height) p.y = 0;
        }
      }

      if (!prefersReducedMotion) {
        animationFrameId = requestAnimationFrame(render);
      }
    };

    render();

    return () => {
      window.removeEventListener('resize', handleResize);
      if (animationFrameId) {
        cancelAnimationFrame(animationFrameId);
      }
    };
  }, []);

  return (
    <div className="fixed inset-0 pointer-events-none overflow-hidden select-none z-0">
      {/* Layer 1: Ambient Lighting Radial Gradients */}
      <div 
        className="absolute -top-40 -left-40 w-[600px] h-[600px] rounded-full blur-[140px] opacity-25"
        style={{ background: 'radial-gradient(circle, rgba(37, 99, 235, 0.8) 0%, transparent 70%)' }}
      />
      <div 
        className="absolute top-1/2 -right-40 w-[550px] h-[550px] rounded-full blur-[140px] opacity-20"
        style={{ background: 'radial-gradient(circle, rgba(13, 148, 136, 0.75) 0%, transparent 70%)' }}
      />
      <div 
        className="absolute -bottom-40 left-1/3 w-[500px] h-[500px] rounded-full blur-[130px] opacity-15"
        style={{ background: 'radial-gradient(circle, rgba(59, 130, 246, 0.6) 0%, transparent 70%)' }}
      />

      {/* Layer 2: Subtle Financial Grid & Coordinate Lines */}
      <svg 
        className="absolute inset-0 w-full h-full opacity-[0.035]"
        xmlns="http://www.w3.org/2000/svg"
      >
        <defs>
          <pattern id="fintech-grid" width="60" height="60" patternUnits="userSpaceOnUse">
            <path d="M 60 0 L 0 0 0 60" fill="none" stroke="#38bdf8" strokeWidth="0.8" />
            <circle cx="60" cy="0" r="1.5" fill="#38bdf8" />
          </pattern>
        </defs>
        <rect width="100%" height="100%" fill="url(#fintech-grid)" />
      </svg>

      {/* Layer 3: Animated Stock Market Line Graphs & Candlesticks (SVG) */}
      <svg
        className="absolute inset-0 w-full h-full opacity-[0.25]"
        preserveAspectRatio="none"
        viewBox="0 0 1440 900"
      >
        {/* Market Curve 1: Electric Blue Bull Trend */}
        <path
          d="M 0,650 Q 250,580 480,480 T 960,340 T 1440,180"
          fill="none"
          stroke="#2563eb"
          strokeWidth="2.5"
          className="animate-market-line"
        />
        {/* Soft fill under Curve 1 */}
        <path
          d="M 0,650 Q 250,580 480,480 T 960,340 T 1440,180 L 1440,900 L 0,900 Z"
          fill="url(#blue-gradient-fill)"
          opacity="0.35"
        />

        {/* Market Curve 2: Teal Secondary Trend Line */}
        <path
          d="M 0,420 C 320,520 620,280 940,380 C 1200,450 1350,260 1440,240"
          fill="none"
          stroke="#0d9488"
          strokeWidth="2"
          className="animate-market-line-fast"
        />

        {/* Decorative Candlestick Elements */}
        {/* Candle 1 (Green/Teal Bullish) */}
        <line x1="280" y1="410" x2="280" y2="530" stroke="#10b981" strokeWidth="1.5" />
        <rect x="273" y="440" width="14" height="55" rx="1.5" fill="#10b981" opacity="0.75" />

        {/* Candle 2 (Blue Accumulation) */}
        <line x1="320" y1="380" x2="320" y2="480" stroke="#38bdf8" strokeWidth="1.5" />
        <rect x="313" y="405" width="14" height="45" rx="1.5" fill="#38bdf8" opacity="0.75" />

        {/* Candle 3 (Right side rally) */}
        <line x1="1180" y1="200" x2="1180" y2="340" stroke="#10b981" strokeWidth="1.5" />
        <rect x="1173" y="230" width="14" height="70" rx="1.5" fill="#10b981" opacity="0.8" />

        <line x1="1220" y1="170" x2="1220" y2="300" stroke="#14b8a6" strokeWidth="1.5" />
        <rect x="1213" y="195" width="14" height="65" rx="1.5" fill="#14b8a6" opacity="0.8" />

        <defs>
          <linearGradient id="blue-gradient-fill" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#2563eb" stopOpacity="0.25" />
            <stop offset="100%" stopColor="#070b14" stopOpacity="0" />
          </linearGradient>
        </defs>
      </svg>

      {/* Layer 4: Interactive Particle Canvas */}
      <canvas ref={canvasRef} className="absolute inset-0 w-full h-full" />

      {/* Layer 5: Naturally Floating ₹ Rupee Currency Glyphs */}
      {floatingRupees.map((item) => (
        <span
          key={`rupee-${item.id}`}
          style={{
            top: item.top,
            left: item.left,
            fontSize: `${item.size}px`,
            opacity: item.opacity,
            animationDuration: item.duration,
            animationDelay: item.delay,
          }}
          className="absolute font-semibold text-accent-blue/80 animate-float-gentle font-sans"
        >
          ₹
        </span>
      ))}

      {/* Layer 6: Subtle Floating Financial Figure Badges */}
      {marketBadges.map((badge) => (
        <div
          key={`badge-${badge.id}`}
          style={{
            top: badge.top,
            left: badge.left,
            animationDuration: badge.speed,
            animationDelay: badge.delay,
          }}
          className="hidden sm:flex flex-col px-3 py-1.5 rounded-xl bg-navy-900/60 backdrop-blur-md border border-navy-700/50 shadow-card animate-float-slow absolute"
        >
          <span className="text-[11px] font-mono font-bold tracking-tight text-white flex items-center gap-1">
            {badge.text}
          </span>
          {badge.subtext && (
            <span className="text-[9px] font-medium text-slate-400 uppercase tracking-wider">
              {badge.subtext}
            </span>
          )}
        </div>
      ))}
    </div>
  );
};
