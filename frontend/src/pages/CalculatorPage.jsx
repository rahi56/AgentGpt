import { useState } from 'react';
import { Calculator } from 'lucide-react';
import { toolApi } from '../api/toolApi';
import Badge from '../components/common/Badge';
import { useToast } from '../hooks/useToast';
import { extractErrorMessage } from '../utils/errorUtils';

const OPERATIONS = [
  { value: 'ADD', label: 'Add (a + b)' },
  { value: 'SUBTRACT', label: 'Subtract (a − b)' },
  { value: 'MULTIPLY', label: 'Multiply (a × b)' },
  { value: 'DIVIDE', label: 'Divide (a ÷ b)' },
  { value: 'PERCENTAGE', label: 'Percentage (a% of b)' },
];

export default function CalculatorPage() {
  const toast = useToast();
  const [operation, setOperation] = useState('PERCENTAGE');
  const [a, setA] = useState('25');
  const [b, setB] = useState('800');
  const [result, setResult] = useState(null);
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleCalculate = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const response = await toolApi.execute('calculator', {
        operation,
        a: Number(a),
        b: Number(b),
      });
      const entry = {
        id: Date.now(),
        ...response.result,
        timestamp: new Date().toLocaleTimeString(),
      };
      setResult(entry);
      setHistory((prev) => [entry, ...prev].slice(0, 15));
    } catch (err) {
      const msg = extractErrorMessage(err, 'Calculation failed.');
      setError(msg);
      toast.error(msg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="mx-auto max-w-4xl p-6 lg:p-8 space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Calculator</h1>
        <p className="mt-1 text-sm text-zinc-500 dark:text-zinc-400">
          Executes the backend <code className="font-mono text-xs">calculator</code> tool via{' '}
          <code className="font-mono text-xs">POST /api/tools/execute</code> using exact <code className="font-mono text-xs">BigDecimal</code> math.
        </p>
      </div>

      <div className="rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 p-6">
        <form onSubmit={handleCalculate} className="grid grid-cols-1 sm:grid-cols-4 gap-4 items-end">
          <div className="sm:col-span-2">
            <label className="block text-xs font-medium text-zinc-600 dark:text-zinc-400 mb-1.5">
              Operation
            </label>
            <select
              value={operation}
              onChange={(e) => setOperation(e.target.value)}
              className="w-full rounded-lg border border-zinc-200 dark:border-zinc-700 bg-zinc-50 dark:bg-zinc-950 px-3 py-2 text-sm outline-none focus:border-zinc-900 dark:focus:border-zinc-300"
            >
              {OPERATIONS.map((op) => (
                <option key={op.value} value={op.value}>
                  {op.label}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-xs font-medium text-zinc-600 dark:text-zinc-400 mb-1.5">
              {operation === 'PERCENTAGE' ? 'Percent (a)' : 'First number (a)'}
            </label>
            <input
              type="number"
              step="any"
              required
              value={a}
              onChange={(e) => setA(e.target.value)}
              className="w-full rounded-lg border border-zinc-200 dark:border-zinc-700 bg-zinc-50 dark:bg-zinc-950 px-3 py-2 text-sm outline-none focus:border-zinc-900 dark:focus:border-zinc-300"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-zinc-600 dark:text-zinc-400 mb-1.5">
              {operation === 'PERCENTAGE' ? 'Base value (b)' : 'Second number (b)'}
            </label>
            <input
              type="number"
              step="any"
              required
              value={b}
              onChange={(e) => setB(e.target.value)}
              className="w-full rounded-lg border border-zinc-200 dark:border-zinc-700 bg-zinc-50 dark:bg-zinc-950 px-3 py-2 text-sm outline-none focus:border-zinc-900 dark:focus:border-zinc-300"
            />
          </div>

          <div className="sm:col-span-4 flex flex-wrap items-center justify-between gap-4 pt-2">
            <button
              type="submit"
              disabled={loading}
              className="inline-flex items-center gap-2 rounded-lg bg-zinc-900 dark:bg-zinc-100 px-4 py-2 text-sm font-medium text-white dark:text-zinc-900 hover:opacity-90 disabled:opacity-50"
            >
              <Calculator className="h-4 w-4" />
              {loading ? 'Calculating...' : 'Calculate'}
            </button>

            {result && (
              <div className="flex items-center gap-3 rounded-lg border border-emerald-200 dark:border-emerald-800 bg-emerald-50 dark:bg-emerald-950/40 px-4 py-2">
                <span className="text-xs font-medium text-emerald-700 dark:text-emerald-300">Result:</span>
                <span className="font-mono text-lg font-semibold text-emerald-900 dark:text-emerald-100">
                  {String(result.result)}
                </span>
              </div>
            )}
          </div>
        </form>

        {error && (
          <div className="mt-4 rounded-lg border border-red-200 dark:border-red-900 bg-red-50 dark:bg-red-950/40 px-3.5 py-2.5 text-sm text-red-700 dark:text-red-300">
            {error}
          </div>
        )}
      </div>

      <div className="rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 p-5">
        <h2 className="text-sm font-semibold mb-3">Session Calculation History</h2>
        {history.length === 0 ? (
          <p className="py-6 text-center text-sm text-zinc-500">No calculations run yet.</p>
        ) : (
          <div className="divide-y divide-zinc-100 dark:divide-zinc-800">
            {history.map((item) => (
              <div key={item.id} className="flex items-center justify-between gap-3 py-2.5 text-sm">
                <div className="flex items-center gap-2.5">
                  <Badge variant="neutral" className="font-mono text-[10px]">{item.operation}</Badge>
                  <span className="font-mono text-zinc-600 dark:text-zinc-400">
                    a={String(item.a)}, b={String(item.b)}
                  </span>
                </div>
                <div className="flex items-center gap-4">
                  <span className="font-mono font-semibold">{String(item.result)}</span>
                  <span className="text-xs text-zinc-400">{item.timestamp}</span>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
