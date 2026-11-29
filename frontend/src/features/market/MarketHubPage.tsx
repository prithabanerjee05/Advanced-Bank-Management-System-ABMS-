import React, { useEffect, useState, useMemo } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import {
  TrendingUp,
  TrendingDown,
  Search,
  Bookmark,
  BookmarkCheck,
  RefreshCw,
  ExternalLink,
  AlertCircle,
  Clock,
  ArrowLeft,
  Building2,
  Info
} from 'lucide-react';
import { apiClient } from '../../services/api';
import { MarketIndex, StockQuote, MarketNews, MarketProviderStatus } from '../../types';

export const MarketHubPage: React.FC = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const selectedSymbolFromUrl = searchParams.get('symbol');
  const selectedIndexFromUrl = searchParams.get('index');

  const [indices, setIndices] = useState<MarketIndex[]>([]);
  const [stocks, setStocks] = useState<StockQuote[]>([]);
  const [news, setNews] = useState<MarketNews[]>([]);
  const [providerStatus, setProviderStatus] = useState<MarketProviderStatus | null>(null);
  const [selectedStock, setSelectedStock] = useState<StockQuote | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [watchlist, setWatchlist] = useState<string[]>(() => {
    const saved = localStorage.getItem('abms_market_watchlist');
    return saved ? JSON.parse(saved) : ['RELIANCE', 'HDFCBANK', 'TCS'];
  });
  const [chartTimeframe, setChartTimeframe] = useState<'1D' | '1W' | '1M' | '1Y'>('1D');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchMarketData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [idxRes, stockRes, newsRes, statusRes] = await Promise.all([
        apiClient.get<MarketIndex[]>('/api/market/indices'),
        apiClient.get<StockQuote[]>('/api/market/stocks'),
        apiClient.get<MarketNews[]>('/api/market/news'),
        apiClient.get<MarketProviderStatus>('/api/market/status'),
      ]);

      setIndices(idxRes.data);
      setStocks(stockRes.data);
      setNews(newsRes.data);
      setProviderStatus(statusRes.data);

      // Select stock by url query or default to first
      if (selectedSymbolFromUrl) {
        const found = stockRes.data.find(s => s.symbol.toUpperCase() === selectedSymbolFromUrl.toUpperCase());
        if (found) setSelectedStock(found);
        else setSelectedStock(stockRes.data[0]);
      } else {
        setSelectedStock(stockRes.data[0]);
      }
    } catch (err: any) {
      console.error('Failed to load market hub data', err);
      setError('Market Data Rail temporarily disconnected or awaiting authorized subscription credentials.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchMarketData();
  }, []);

  useEffect(() => {
    if (selectedSymbolFromUrl && stocks.length > 0) {
      const found = stocks.find(s => s.symbol.toUpperCase() === selectedSymbolFromUrl.toUpperCase());
      if (found) setSelectedStock(found);
    }
  }, [selectedSymbolFromUrl, stocks]);

  const toggleWatchlist = (symbol: string) => {
    setWatchlist((prev) => {
      const next = prev.includes(symbol) ? prev.filter(s => s !== symbol) : [...prev, symbol];
      localStorage.setItem('abms_market_watchlist', JSON.stringify(next));
      return next;
    });
  };

  const filteredStocks = useMemo(() => {
    if (!searchQuery.trim()) return stocks;
    const q = searchQuery.toLowerCase();
    return stocks.filter(s => s.symbol.toLowerCase().includes(q) || s.companyName.toLowerCase().includes(q));
  }, [stocks, searchQuery]);

  const watchlistStocks = useMemo(() => {
    return stocks.filter(s => watchlist.includes(s.symbol));
  }, [stocks, watchlist]);

  return (
    <div className="space-y-6">
      {/* Top Header & Breadcrumb */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 p-6 rounded-3xl bg-white/80 backdrop-blur-xl border border-sky-200/80 shadow-icy-card">
        <div>
          <div className="flex items-center gap-2 mb-2">
            <Link
              to="/dashboard"
              className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-accent-blue transition-colors"
            >
              <ArrowLeft className="h-3.5 w-3.5" />
              <span>Back to Dashboard</span>
            </Link>
            <span className="text-slate-300">/</span>
            <span className="text-xs font-bold text-accent-blue bg-sky-50 px-2.5 py-0.5 rounded-full border border-sky-200">
              Internal Stock Market Hub
            </span>
          </div>

          <h1 className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight flex items-center gap-3">
            <span>Capital Markets Intelligence</span>
            <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
              <span className="h-2 w-2 rounded-full bg-emerald-500 animate-pulse" />
              NSE / BSE FEED
            </span>
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Real-time equity market analysis, benchmark surveillance, and SEBI regulatory news
          </p>
        </div>

        <div className="flex items-center gap-3">
          <button
            onClick={fetchMarketData}
            disabled={loading}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl text-xs font-semibold bg-white hover:bg-sky-50 text-slate-700 border border-sky-200 shadow-sm transition-all hover:scale-105 duration-200 cursor-pointer disabled:opacity-50"
          >
            <RefreshCw className={`h-3.5 w-3.5 text-accent-blue ${loading ? 'animate-spin' : ''}`} />
            <span>Sync Market Feeds</span>
          </button>
        </div>
      </div>

      {error && (
        <div className="p-4 rounded-2xl bg-amber-50 border border-amber-200 flex items-center gap-3 text-amber-800 text-sm">
          <AlertCircle className="h-5 w-5 shrink-0 text-amber-600" />
          <span>{error}</span>
        </div>
      )}

      {/* 1. Market Overview Indices (NIFTY 50, SENSEX, BANK NIFTY) */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
        {indices.map((idx) => {
          const isUp = idx.change >= 0;
          const isHighlighted = selectedIndexFromUrl && idx.indexName.toLowerCase().includes(selectedIndexFromUrl.toLowerCase());
          return (
            <div
              key={idx.ticker}
              id={`index-${idx.ticker}`}
              className={`p-5 rounded-3xl bg-white/80 backdrop-blur-xl border transition-all duration-300 shadow-icy-card hover:shadow-icy-hover ${
                isHighlighted ? 'ring-2 ring-accent-blue border-accent-blue' : 'border-sky-200/80'
              }`}
            >
              <div className="flex items-center justify-between mb-3">
                <div>
                  <span className="text-xs font-bold uppercase tracking-wider text-slate-400 block">
                    Benchmark Index
                  </span>
                  <span className="text-base font-extrabold text-slate-900 block mt-0.5">
                    {idx.indexName}
                  </span>
                </div>
                <div className={`h-10 w-10 rounded-2xl flex items-center justify-center text-white shadow-md ${
                  isUp ? 'bg-gradient-to-tr from-emerald-500 to-teal-400' : 'bg-gradient-to-tr from-rose-500 to-amber-500'
                }`}>
                  {isUp ? <TrendingUp className="h-5 w-5" /> : <TrendingDown className="h-5 w-5" />}
                </div>
              </div>

              <div className="flex items-baseline gap-2">
                <span className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight font-mono">
                  {idx.currentValue.toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                </span>
                <span className={`text-xs font-bold flex items-center gap-0.5 ${isUp ? 'text-emerald-600' : 'text-rose-600'}`}>
                  {isUp ? '▲ +' : '▼ '}{idx.change.toFixed(2)} ({idx.changePercent > 0 ? '+' : ''}{idx.changePercent.toFixed(2)}%)
                </span>
              </div>

              {/* Sparkline mini svg */}
              <div className="mt-4 pt-3 border-t border-sky-100 flex items-center justify-between text-[11px] text-slate-400">
                <span className="truncate max-w-[170px]">{idx.dataSource}</span>
                <span className="font-semibold text-sky-700 bg-sky-50 px-2 py-0.5 rounded-full border border-sky-200">
                  {idx.status}
                </span>
              </div>
            </div>
          );
        })}
      </div>

      {/* Main Stock Search, Active Stock Detail & Interactive Chart */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: Stock Search & Watchlist Selector */}
        <div className="p-6 rounded-3xl bg-white/80 backdrop-blur-xl border border-sky-200/80 shadow-icy-card flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
                <Building2 className="h-5 w-5 text-accent-blue" />
                <span>Listed Securities</span>
              </h2>
              <span className="text-xs font-semibold text-slate-500 font-mono">
                {stocks.length} Tracked
              </span>
            </div>

            {/* Search Input */}
            <div className="relative mb-4">
              <Search className="h-4 w-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search symbol (e.g. RELIANCE, TCS)..."
                className="w-full pl-9 pr-4 py-2.5 rounded-2xl bg-sky-50/70 border border-sky-200/80 text-xs text-slate-800 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-accent-blue/30 focus:border-accent-blue transition-all"
              />
            </div>

            {/* Watchlist Quick Filter */}
            {watchlistStocks.length > 0 && (
              <div className="mb-4">
                <span className="text-[10px] font-bold uppercase tracking-wider text-slate-400 block mb-2">
                  My Watchlist
                </span>
                <div className="flex flex-wrap gap-1.5">
                  {watchlistStocks.map(s => (
                    <button
                      key={s.symbol}
                      onClick={() => {
                        setSelectedStock(s);
                        setSearchParams({ symbol: s.symbol });
                      }}
                      className={`px-2.5 py-1 rounded-xl text-xs font-semibold transition-all cursor-pointer ${
                        selectedStock?.symbol === s.symbol
                          ? 'bg-accent-blue text-white shadow-xs'
                          : 'bg-white hover:bg-sky-50 text-slate-700 border border-sky-200'
                      }`}
                    >
                      {s.symbol}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {/* Filtered Stock List */}
            <div className="space-y-2 max-h-[360px] overflow-y-auto pr-1">
              {filteredStocks.map((s) => {
                const isSelected = selectedStock?.symbol === s.symbol;
                const isUp = s.change >= 0;
                return (
                  <div
                    key={s.symbol}
                    onClick={() => {
                      setSelectedStock(s);
                      setSearchParams({ symbol: s.symbol });
                    }}
                    className={`p-3 rounded-2xl border transition-all cursor-pointer flex items-center justify-between ${
                      isSelected
                        ? 'bg-gradient-to-r from-sky-50 to-white border-accent-blue shadow-sm'
                        : 'bg-white/60 hover:bg-white border-sky-100 hover:shadow-xs'
                    }`}
                  >
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="font-bold text-xs text-slate-900 font-mono">{s.symbol}</span>
                        <span className="text-[10px] text-slate-400 font-semibold">{s.exchange}</span>
                      </div>
                      <span className="text-[11px] text-slate-500 block truncate max-w-[140px]">
                        {s.companyName}
                      </span>
                    </div>

                    <div className="text-right">
                      <span className="font-mono font-bold text-xs text-slate-800 block">
                        ₹{s.currentPrice.toFixed(2)}
                      </span>
                      <span className={`text-[10px] font-bold ${isUp ? 'text-emerald-600' : 'text-rose-600'}`}>
                        {isUp ? '+' : ''}{s.changePercent.toFixed(2)}%
                      </span>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          <div className="mt-4 pt-3 border-t border-sky-100 text-center">
            <span className="text-[10px] text-slate-400">
              Informational inspection rail • Regulatory compliance SEBI/NSE
            </span>
          </div>
        </div>

        {/* Right Column (2 cols): Selected Stock Details & Interactive Chart Panel */}
        <div className="lg:col-span-2 space-y-6">
          {selectedStock ? (
            <div className="p-6 rounded-3xl bg-white/80 backdrop-blur-xl border border-sky-200/80 shadow-icy-card space-y-6">
              {/* Header Info */}
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-sky-100">
                <div>
                  <div className="flex items-center gap-2">
                    <h2 className="text-xl font-bold text-slate-900 font-mono">
                      {selectedStock.symbol}
                    </h2>
                    <span className="text-xs font-semibold px-2 py-0.5 rounded-full bg-sky-100 text-sky-800 border border-sky-200">
                      {selectedStock.exchange}
                    </span>
                    <button
                      onClick={() => toggleWatchlist(selectedStock.symbol)}
                      className="p-1 rounded-lg text-slate-400 hover:text-accent-blue transition-colors cursor-pointer"
                      title="Toggle Watchlist"
                    >
                      {watchlist.includes(selectedStock.symbol) ? (
                        <BookmarkCheck className="h-4 w-4 text-accent-blue fill-accent-blue/20" />
                      ) : (
                        <Bookmark className="h-4 w-4" />
                      )}
                    </button>
                  </div>
                  <p className="text-xs text-slate-500 mt-0.5">{selectedStock.companyName}</p>
                </div>

                <div className="text-left sm:text-right">
                  <div className="text-2xl sm:text-3xl font-extrabold text-slate-900 font-mono">
                    ₹{selectedStock.currentPrice.toFixed(2)}
                  </div>
                  <div className={`text-xs font-bold ${selectedStock.change >= 0 ? 'text-emerald-600' : 'text-rose-600'}`}>
                    {selectedStock.change >= 0 ? '▲ +' : '▼ '}{selectedStock.change.toFixed(2)} ({selectedStock.changePercent > 0 ? '+' : ''}{selectedStock.changePercent.toFixed(2)}%)
                  </div>
                </div>
              </div>

              {/* Timeframe Buttons */}
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold uppercase tracking-wider text-slate-400">
                  Price Performance History
                </span>
                <div className="flex items-center gap-1 bg-sky-50 p-1 rounded-xl border border-sky-200">
                  {(['1D', '1W', '1M', '1Y'] as const).map((tf) => (
                    <button
                      key={tf}
                      onClick={() => setChartTimeframe(tf)}
                      className={`px-3 py-1 rounded-lg text-xs font-semibold transition-all cursor-pointer ${
                        chartTimeframe === tf
                          ? 'bg-accent-blue text-white shadow-xs'
                          : 'text-slate-600 hover:text-slate-900'
                      }`}
                    >
                      {tf}
                    </button>
                  ))}
                </div>
              </div>

              {/* Holographic Chart Area */}
              <div className="h-48 sm:h-56 w-full rounded-2xl bg-gradient-to-b from-sky-50/70 to-white p-4 border border-sky-100 flex flex-col justify-between relative overflow-hidden">
                <svg className="w-full h-full overflow-visible" preserveAspectRatio="none" viewBox="0 0 500 150">
                  <defs>
                    <linearGradient id="stockChartGrad" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="0%" stopColor="#0284c7" stopOpacity="0.4" />
                      <stop offset="100%" stopColor="#ffffff" stopOpacity="0.0" />
                    </linearGradient>
                  </defs>
                  {/* Stock Plot Line */}
                  <path
                    d="M 0,110 Q 90,80 180,95 T 340,40 T 500,20"
                    fill="none"
                    stroke="#0284c7"
                    strokeWidth="3"
                    className="animate-market-line"
                  />
                  <path
                    d="M 0,110 Q 90,80 180,95 T 340,40 T 500,20 L 500,150 L 0,150 Z"
                    fill="url(#stockChartGrad)"
                  />
                  {/* Candlestick highlight in chart */}
                  <line x1="380" y1="20" x2="380" y2="90" stroke="#059669" strokeWidth="1.5" />
                  <rect x="374" y="35" width="12" height="40" rx="1.5" fill="#10b981" opacity="0.75" />
                </svg>

                <div className="flex items-center justify-between text-[11px] text-slate-400 border-t border-sky-100 pt-2 z-10">
                  <span>Open: ₹{selectedStock.openPrice.toFixed(2)}</span>
                  <span>High: ₹{selectedStock.highPrice.toFixed(2)}</span>
                  <span>Low: ₹{selectedStock.lowPrice.toFixed(2)}</span>
                  <span>Vol: {(selectedStock.volume / 100000).toFixed(2)}L</span>
                </div>
              </div>

              {/* Stock Fundamentals Table */}
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 p-4 rounded-2xl bg-sky-50/50 border border-sky-100">
                <div>
                  <span className="text-[10px] font-semibold text-slate-400 uppercase tracking-wider block">
                    Previous Close
                  </span>
                  <span className="text-xs font-bold text-slate-800 font-mono mt-0.5 block">
                    ₹{selectedStock.previousClose.toFixed(2)}
                  </span>
                </div>
                <div>
                  <span className="text-[10px] font-semibold text-slate-400 uppercase tracking-wider block">
                    Day's High / Low
                  </span>
                  <span className="text-xs font-bold text-slate-800 font-mono mt-0.5 block">
                    ₹{selectedStock.highPrice} / ₹{selectedStock.lowPrice}
                  </span>
                </div>
                <div>
                  <span className="text-[10px] font-semibold text-slate-400 uppercase tracking-wider block">
                    Trading Volume
                  </span>
                  <span className="text-xs font-bold text-slate-800 font-mono mt-0.5 block">
                    {selectedStock.volume.toLocaleString('en-IN')}
                  </span>
                </div>
                <div>
                  <span className="text-[10px] font-semibold text-slate-400 uppercase tracking-wider block">
                    Data Source
                  </span>
                  <span className="text-xs font-bold text-slate-800 mt-0.5 block truncate">
                    {selectedStock.dataSource}
                  </span>
                </div>
              </div>
            </div>
          ) : (
            <div className="p-12 text-center rounded-3xl bg-white/80 border border-sky-200 text-slate-400">
              Select a stock from the list to view live technical charts.
            </div>
          )}
        </div>
      </div>

      {/* 5. Market News & Source Attributions */}
      <div className="p-6 rounded-3xl bg-white/80 backdrop-blur-xl border border-sky-200/80 shadow-icy-card">
        <div className="flex items-center justify-between mb-5">
          <div className="flex items-center gap-3">
            <div className="h-10 w-10 rounded-xl bg-sky-100 text-accent-blue flex items-center justify-center">
              <Info className="h-5 w-5" />
            </div>
            <div>
              <h2 className="text-base font-bold text-slate-900">Financial News & Regulatory Bulletins</h2>
              <p className="text-xs text-slate-500">Official dispatches with full publisher attribution</p>
            </div>
          </div>
          <span className="text-[11px] font-semibold text-slate-400">
            Updated {news.length} articles
          </span>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
          {news.map((item) => (
            <div
              key={item.id}
              className="p-5 rounded-2xl bg-white/70 border border-sky-100 hover:border-sky-300 transition-all flex flex-col justify-between shadow-xs hover:shadow-md"
            >
              <div>
                <div className="flex items-center justify-between mb-2">
                  <span className="text-[10px] font-bold text-accent-blue bg-sky-50 px-2 py-0.5 rounded-full border border-sky-200">
                    {item.category}
                  </span>
                  <span className="text-[10px] text-slate-400 flex items-center gap-1">
                    <Clock className="h-3 w-3" />
                    {item.publishedAt.split(' ')[0]}
                  </span>
                </div>

                <h3 className="text-xs font-bold text-slate-900 leading-snug mb-2 line-clamp-2">
                  {item.title}
                </h3>
                <p className="text-[11px] text-slate-600 line-clamp-3 leading-relaxed mb-4">
                  {item.summary}
                </p>
              </div>

              <div className="pt-3 border-t border-sky-100 flex items-center justify-between text-[11px]">
                <span className="font-semibold text-slate-500 truncate max-w-[150px]">
                  {item.publisher}
                </span>
                <a
                  href={item.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="font-bold text-accent-blue hover:text-sky-700 inline-flex items-center gap-1"
                >
                  <span>Read Source</span>
                  <ExternalLink className="h-3 w-3" />
                </a>
              </div>
            </div>
          ))}
        </div>

        {/* Data Freshness and Regulatory Source Attribution Footer */}
        <div className="mt-6 pt-4 border-t border-sky-100 flex flex-wrap items-center justify-between gap-3 text-[11px] text-slate-400">
          <div>
            <span>Data Provider: </span>
            <span className="font-semibold text-slate-700">{providerStatus?.providerName || 'NSE & BSE Regulatory Feeds'}</span>
            <span> • Status: </span>
            <span className="font-semibold text-emerald-600">{providerStatus?.feedStatus || 'ONLINE'}</span>
          </div>
          <div>
            <span>Compliance: {providerStatus?.refreshInterval || '15-min Delayed'}</span>
          </div>
        </div>
      </div>
    </div>
  );
};
