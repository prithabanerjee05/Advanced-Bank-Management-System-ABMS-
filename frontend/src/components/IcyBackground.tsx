import React, { useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';

interface Particle {
  x: number;
  y: number;
  baseX: number;
  baseY: number;
  vx: number;
  vy: number;
  radius: number;
  color: string;
  alpha: number;
  depth: 'foreground' | 'midground' | 'background';
}

interface FloatingRupee {
  id: number;
  size: number;
  top: string;
  left: string;
  duration: string;
  delay: string;
  opacity: number;
  parallaxFactor: number;
}

interface FinancialFigure {
  id: number;
  text: string;
  subtext?: string;
  top: string;
  left: string;
  speed: string;
  delay: string;
  isPositive?: boolean;
}

interface TickerSnippet {
  id: number;
  badge: string;
  label: string;
  top: string;
  left: string;
  speed: string;
  delay: string;
  link: string;
}

export const IcyBackground: React.FC = () => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const cursorGlowRef = useRef<HTMLDivElement | null>(null);
  const navigate = useNavigate();

  // Floating Rupee glyphs strictly concentrated around outer perimeter / edges
  const floatingRupees: FloatingRupee[] = [
    { id: 1, size: 36, top: '12%', left: '18%', duration: '14s', delay: '0s', opacity: 0.28, parallaxFactor: 1.5 },
    { id: 2, size: 48, top: '22%', left: '91%', duration: '18s', delay: '1.5s', opacity: 0.22, parallaxFactor: -1.2 },
    { id: 3, size: 28, top: '68%', left: '94%', duration: '15s', delay: '3s', opacity: 0.25, parallaxFactor: 1.8 },
    { id: 4, size: 42, top: '84%', left: '84%', duration: '20s', delay: '0.8s', opacity: 0.24, parallaxFactor: -1.4 },
    { id: 5, size: 54, top: '6%', left: '78%', duration: '22s', delay: '2.5s', opacity: 0.18, parallaxFactor: 2.0 },
    { id: 6, size: 32, top: '88%', left: '20%', duration: '16s', delay: '4s', opacity: 0.26, parallaxFactor: -1.6 },
    { id: 7, size: 44, top: '48%', left: '96%', duration: '19s', delay: '2s', opacity: 0.20, parallaxFactor: 1.3 },
    { id: 8, size: 38, top: '82%', left: '4%', duration: '17s', delay: '3.5s', opacity: 0.22, parallaxFactor: -1.5 },
  ];

  // Floating decorative financial figures along outer corners/edges (Clickable -> Stock Market Hub)
  const financialFigures: FinancialFigure[] = [
    { id: 1, text: '₹1,25,000', subtext: 'CLEARING', isPositive: true, top: '9%', left: '16%', speed: '18s', delay: '0s' },
    { id: 2, text: '+2.45%', subtext: 'GROWTH', isPositive: true, top: '14%', left: '88%', speed: '21s', delay: '1s' },
    { id: 3, text: '▲ 1.82%', subtext: 'MARKET INDEX', isPositive: true, top: '75%', left: '89%', speed: '23s', delay: '2.5s' },
    { id: 4, text: '-0.65%', subtext: 'BANK RATE', isPositive: false, top: '86%', left: '12%', speed: '19s', delay: '3s' },
    { id: 5, text: '₹75,400', subtext: 'SETTLED', isPositive: true, top: '92%', left: '76%', speed: '24s', delay: '1.5s' },
  ];

  // Slim glass ticker snippets around outer perimeter (Clickable -> Stock Market Hub)
  const tickerSnippets: TickerSnippet[] = [
    { id: 1, badge: 'NIFTY 50', label: 'MARKET TREND', top: '5%', left: '83%', speed: '26s', delay: '0s', link: '/market?index=NIFTY50' },
    { id: 2, badge: 'SENSEX', label: 'MARKET WATCH', top: '60%', left: '92%', speed: '28s', delay: '4s', link: '/market?index=SENSEX' },
    { id: 3, badge: 'MARKET ACTIVITY', label: 'VOLATILITY LOW', top: '94%', left: '28%', speed: '25s', delay: '2s', link: '/market' },
    { id: 4, badge: 'ISO-20022', label: 'REAL-TIME RAIL', top: '4%', left: '26%', speed: '22s', delay: '3s', link: '/market' },
  ];

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const isTouch = window.matchMedia('(pointer: coarse)').matches;

    let animationFrameId: number;
    let width = (canvas.width = window.innerWidth);
    let height = (canvas.height = window.innerHeight);

    // Cursor tracking with smooth lerp
    const mouse = {
      x: width / 2,
      y: height / 2,
      targetX: width / 2,
      targetY: height / 2,
      active: false,
    };

    const handlePointerMove = (e: MouseEvent) => {
      mouse.targetX = e.clientX;
      mouse.targetY = e.clientY;
      mouse.active = true;
    };

    const handleResize = () => {
      if (!canvas) return;
      width = canvas.width = window.innerWidth;
      height = canvas.height = window.innerHeight;
    };

    window.addEventListener('mousemove', handlePointerMove, { passive: true });
    window.addEventListener('resize', handleResize);

    // Light specks and icy particles
    const particleCount = width < 768 ? 22 : 45;
    const particles: Particle[] = [];
    const colors = ['#2563eb', '#38bdf8', '#0284c7', '#06b6d4', '#bae6fd', '#ffffff'];

    for (let i = 0; i < particleCount; i++) {
      const biasX = Math.random() < 0.6 ? (Math.random() < 0.5 ? Math.random() * width * 0.28 : width * (0.72 + Math.random() * 0.28)) : Math.random() * width;
      const biasY = Math.random() < 0.5 ? (Math.random() < 0.5 ? Math.random() * height * 0.28 : height * (0.72 + Math.random() * 0.28)) : Math.random() * height;

      // Assign depth plane: background (small/slow), midground (standard), foreground (larger/responsive)
      const depthPlane: 'foreground' | 'midground' | 'background' =
        i % 3 === 0 ? 'foreground' : (i % 3 === 1 ? 'midground' : 'background');
      const depthMultiplier = depthPlane === 'foreground' ? 1.4 : (depthPlane === 'midground' ? 1.0 : 0.6);

      particles.push({
        x: biasX,
        y: biasY,
        baseX: biasX,
        baseY: biasY,
        vx: (Math.random() - 0.5) * 0.38 * depthMultiplier,
        vy: (Math.random() - 0.5) * 0.32 * depthMultiplier,
        radius: (Math.random() * 1.8 + 1) * depthMultiplier,
        color: colors[Math.floor(Math.random() * colors.length)],
        alpha: (Math.random() * 0.4 + 0.2) * (depthPlane === 'background' ? 0.7 : 1.0),
        depth: depthPlane,
      });
    }

    const render = () => {
      // Smooth lerp cursor tracking
      if (!isTouch && mouse.active) {
        mouse.x += (mouse.targetX - mouse.x) * 0.08;
        mouse.y += (mouse.targetY - mouse.y) * 0.08;

        if (cursorGlowRef.current) {
          cursorGlowRef.current.style.transform = `translate3d(${mouse.x - 220}px, ${mouse.y - 220}px, 0)`;
        }
      }

      ctx.clearRect(0, 0, width, height);

      // Render subtle connection lines between nearby particles
      const maxDistance = width < 768 ? 85 : 120;
      for (let i = 0; i < particles.length; i++) {
        for (let j = i + 1; j < particles.length; j++) {
          const dx = particles[i].x - particles[j].x;
          const dy = particles[i].y - particles[j].y;
          const dist = Math.sqrt(dx * dx + dy * dy);

          if (dist < maxDistance) {
            const lineAlpha = (1 - dist / maxDistance) * 0.14;
            ctx.strokeStyle = `rgba(56, 189, 248, ${lineAlpha})`;
            ctx.lineWidth = 0.8;
            ctx.beginPath();
            ctx.moveTo(particles[i].x, particles[i].y);
            ctx.lineTo(particles[j].x, particles[j].y);
            ctx.stroke();
          }
        }
      }

      // Draw and update particles (with gentle cursor repulsion)
      for (const p of particles) {
        ctx.save();
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.radius, 0, Math.PI * 2);
        ctx.fillStyle = p.color;
        ctx.globalAlpha = p.alpha;
        ctx.shadowColor = '#38bdf8';
        ctx.shadowBlur = 8;
        ctx.fill();
        ctx.restore();

        if (!prefersReducedMotion) {
          p.x += p.vx;
          p.y += p.vy;

          // Gentle repulsion when mouse is near
          if (mouse.active && !isTouch) {
            const dx = p.x - mouse.x;
            const dy = p.y - mouse.y;
            const dist = Math.sqrt(dx * dx + dy * dy);
            const repelRadius = 140;

            if (dist < repelRadius && dist > 0) {
              const force = (repelRadius - dist) / repelRadius;
              const angle = Math.atan2(dy, dx);
              p.x += Math.cos(angle) * force * 1.5;
              p.y += Math.sin(angle) * force * 1.5;
            }
          }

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
      window.removeEventListener('mousemove', handlePointerMove);
      window.removeEventListener('resize', handleResize);
      if (animationFrameId) {
        cancelAnimationFrame(animationFrameId);
      }
    };
  }, []);

  return (
    <div className="fixed inset-0 pointer-events-none overflow-hidden select-none z-0">
      {/* Dynamic Base Gradient with continuous subtle color shifting across icy blues */}
      <div className="absolute inset-0 bg-gradient-to-br from-[#ebf5fe] via-[#ddf0fd] to-[#d0e8fc] animate-gradient-shift opacity-95" />

      {/* Cursor-Following Soft Blue Radial Light Bloom */}
      <div
        ref={cursorGlowRef}
        className="hidden md:block absolute top-0 left-0 w-[440px] h-[440px] rounded-full blur-[100px] pointer-events-none z-0 will-change-transform opacity-60"
        style={{
          background: 'radial-gradient(circle, rgba(56, 189, 248, 0.38) 0%, rgba(14, 165, 233, 0.18) 45%, transparent 75%)',
          transform: 'translate3d(-500px, -500px, 0)',
        }}
      />

      {/* Perimeter Liquid Blooms (Outer corners & edges) */}
      <div
        className="absolute -top-32 -left-32 w-[650px] h-[650px] rounded-full blur-[110px] opacity-65 animate-liquid-orb-1"
        style={{
          background: 'radial-gradient(circle, rgba(56, 189, 248, 0.5) 0%, rgba(14, 165, 233, 0.25) 50%, transparent 75%)'
        }}
      />

      <div
        className="absolute -bottom-40 -right-40 w-[720px] h-[720px] rounded-full blur-[125px] opacity-60 animate-liquid-orb-2"
        style={{
          background: 'radial-gradient(circle, rgba(6, 182, 212, 0.45) 0%, rgba(37, 99, 235, 0.3) 50%, transparent 75%)'
        }}
      />

      <div
        className="absolute -top-36 -right-36 w-[600px] h-[600px] rounded-full blur-[120px] opacity-50 animate-liquid-orb-3"
        style={{
          background: 'radial-gradient(circle, rgba(14, 165, 233, 0.4) 0%, rgba(186, 230, 253, 0.3) 50%, transparent 70%)'
        }}
      />

      {/* Subtle Financial Grid Coordinate Lines along outer frame */}
      <svg
        className="absolute inset-0 w-full h-full opacity-[0.04]"
        xmlns="http://www.w3.org/2000/svg"
      >
        <defs>
          <pattern id="icy-grid" width="50" height="50" patternUnits="userSpaceOnUse">
            <path d="M 50 0 L 0 0 0 50" fill="none" stroke="#0284c7" strokeWidth="0.8" />
            <circle cx="50" cy="0" r="1.5" fill="#0284c7" />
          </pattern>
        </defs>
        <rect width="100%" height="100%" fill="url(#icy-grid)" />
      </svg>

      {/* Animated Stock Market Line Graphs & Candlesticks (Clickable) */}
      <svg
        className="absolute inset-0 w-full h-full opacity-25"
        preserveAspectRatio="none"
        viewBox="0 0 1440 900"
      >
        <path
          d="M 920,320 Q 1120,240 1280,140 T 1440,90"
          fill="none"
          stroke="#0284c7"
          strokeWidth="2.5"
          className="animate-market-line pointer-events-auto cursor-pointer"
          onClick={() => navigate('/market')}
        />
        <path
          d="M 920,320 Q 1120,240 1280,140 T 1440,90 L 1440,400 L 920,400 Z"
          fill="url(#sky-gradient-fill)"
          opacity="0.3"
          className="pointer-events-auto cursor-pointer"
          onClick={() => navigate('/market')}
        />

        <path
          d="M 0,780 C 180,720 320,830 480,760 C 580,720 680,750 780,820"
          fill="none"
          stroke="#0d9488"
          strokeWidth="2"
          className="animate-market-line-fast pointer-events-auto cursor-pointer"
          onClick={() => navigate('/market')}
        />

        {/* Decorative Candlestick Elements on Right Margin */}
        <line x1="1340" y1="120" x2="1340" y2="240" stroke="#0284c7" strokeWidth="1.5" />
        <rect
          x="1333"
          y="145"
          width="14"
          height="60"
          rx="1.5"
          fill="#38bdf8"
          opacity="0.65"
          className="pointer-events-auto cursor-pointer hover:opacity-100 hover:scale-110 transition-transform"
          onClick={() => navigate('/market?symbol=RELIANCE')}
        />

        <line x1="1380" y1="90" x2="1380" y2="210" stroke="#059669" strokeWidth="1.5" />
        <rect
          x="1373"
          y="110"
          width="14"
          height="70"
          rx="1.5"
          fill="#10b981"
          opacity="0.65"
          className="pointer-events-auto cursor-pointer hover:opacity-100 hover:scale-110 transition-transform"
          onClick={() => navigate('/market?symbol=TCS')}
        />

        {/* Decorative Candlestick Elements on Left Margin */}
        <line x1="80" y1="720" x2="80" y2="820" stroke="#0284c7" strokeWidth="1.5" />
        <rect
          x="73"
          y="745"
          width="14"
          height="50"
          rx="1.5"
          fill="#0284c7"
          opacity="0.55"
          className="pointer-events-auto cursor-pointer hover:opacity-100 hover:scale-110 transition-transform"
          onClick={() => navigate('/market?symbol=HDFCBANK')}
        />

        <defs>
          <linearGradient id="sky-gradient-fill" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#38bdf8" stopOpacity="0.35" />
            <stop offset="100%" stopColor="#ffffff" stopOpacity="0" />
          </linearGradient>
        </defs>
      </svg>

      {/* Floating Particles Canvas */}
      <canvas ref={canvasRef} className="absolute inset-0 w-full h-full" />

      {/* Floating ₹ Rupee Currency Glyphs (Perimeter Distributed with gentle parallax) */}
      {floatingRupees.map((item) => (
        <span
          key={`icy-rupee-${item.id}`}
          style={{
            top: item.top,
            left: item.left,
            fontSize: `${item.size}px`,
            opacity: item.opacity,
            animationDuration: item.duration,
            animationDelay: item.delay,
          }}
          className="absolute font-semibold text-sky-600/80 animate-float-gentle font-sans drop-shadow-sm select-none transition-transform duration-300"
        >
          ₹
        </span>
      ))}

      {/* Floating Decorative Financial Figure Badges (Outer Edges & Corners) - Clickable with Tooltip */}
      {financialFigures.map((fig) => (
        <div
          key={`fig-${fig.id}`}
          onClick={() => navigate('/market')}
          style={{
            top: fig.top,
            left: fig.left,
            animationDuration: fig.speed,
            animationDelay: fig.delay,
          }}
          className="group hidden sm:flex flex-col px-3.5 py-2 rounded-2xl bg-white/75 backdrop-blur-md border border-white/95 shadow-sm animate-float-slow absolute pointer-events-auto cursor-pointer hover:scale-110 hover:bg-white hover:border-accent-blue/50 hover:shadow-icy-glow transition-all duration-300"
        >
          <span className="text-[11px] font-mono font-bold tracking-tight text-slate-800 flex items-center gap-1 group-hover:text-accent-blue transition-colors">
            {fig.text}
          </span>
          {fig.subtext && (
            <span className="text-[9px] font-bold text-sky-600 uppercase tracking-wider">
              {fig.subtext}
            </span>
          )}
          {/* Subtle Hover Tooltip */}
          <span className="absolute -bottom-7 left-1/2 -translate-x-1/2 px-2 py-0.5 rounded-lg bg-slate-900/90 text-white text-[9px] font-semibold whitespace-nowrap opacity-0 group-hover:opacity-100 transition-opacity pointer-events-none shadow-md">
            View Market Hub
          </span>
        </div>
      ))}

      {/* Decorative Ticker Snippets (Slim Glass Panels on Outer Margin) - Clickable with Tooltip */}
      {tickerSnippets.map((t) => (
        <div
          key={`ticker-${t.id}`}
          onClick={() => navigate(t.link)}
          style={{
            top: t.top,
            left: t.left,
            animationDuration: t.speed,
            animationDelay: t.delay,
          }}
          className="group hidden md:flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-white/70 backdrop-blur-md border border-white/90 shadow-xs animate-float-slow absolute pointer-events-auto cursor-pointer hover:scale-108 hover:bg-white hover:border-accent-blue/60 hover:shadow-icy-glow transition-all duration-300"
        >
          <span className="h-1.5 w-1.5 rounded-full bg-accent-blue animate-pulse" />
          <span className="text-[10px] font-mono font-bold text-slate-800 group-hover:text-accent-blue transition-colors">{t.badge}</span>
          <span className="text-[9px] font-semibold text-slate-500 uppercase tracking-wider">{t.label}</span>
          {/* Subtle Hover Tooltip */}
          <span className="absolute -bottom-7 left-1/2 -translate-x-1/2 px-2 py-0.5 rounded-lg bg-slate-900/90 text-white text-[9px] font-semibold whitespace-nowrap opacity-0 group-hover:opacity-100 transition-opacity pointer-events-none shadow-md">
            Open {t.badge} Analysis
          </span>
        </div>
      ))}

      {/* Clean Centre Glow Shield — Soft pale-blue radial gradient to keep central dashboard clean & readable */}
      <div
        className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[65vw] h-[75vh] rounded-[4rem] pointer-events-none opacity-40 blur-[80px]"
        style={{
          background: 'radial-gradient(ellipse at center, rgba(255, 255, 255, 0.95) 0%, rgba(240, 248, 255, 0.8) 60%, transparent 100%)'
        }}
      />
    </div>
  );
};
