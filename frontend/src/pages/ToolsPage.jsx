import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Wrench, ArrowUpRight } from 'lucide-react';
import { toolApi } from '../api/toolApi';
import Badge from '../components/common/Badge';
import EmptyState from '../components/common/EmptyState';
import { SkeletonCard } from '../components/common/Skeleton';
import { extractErrorMessage } from '../utils/errorUtils';

const TOOL_OPERATIONS = {
  task_management: ['CREATE', 'LIST', 'GET', 'UPDATE', 'DELETE'],
  calculator: ['ADD', 'SUBTRACT', 'MULTIPLY', 'DIVIDE', 'PERCENTAGE'],
  datetime_tool: ['CURRENT_DATE', 'CURRENT_TIME', 'CURRENT_DATETIME', 'DAY_OF_WEEK', 'DATE_DIFFERENCE', 'ADD_DAYS'],
  weather_tool: ['CURRENT_WEATHER', 'WEATHER_FORECAST'],
  web_search: ['SEARCH'],
  notes_tool: ['CREATE', 'LIST', 'GET', 'UPDATE', 'DELETE'],
  reminder_tool: ['CREATE', 'LIST', 'GET', 'DELETE'],
  email_tool: ['DRAFT', 'SEND (Approval required)'],
};

export default function ToolsPage() {
  const [tools, setTools] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    toolApi
      .list()
      .then((list) => setTools(list || []))
      .catch((err) => setError(extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="mx-auto max-w-6xl p-6 lg:p-8 space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Tools Explorer</h1>
        <p className="mt-1 text-sm text-zinc-500 dark:text-zinc-400">
          Live tools registered in the backend <code className="font-mono text-xs">ToolRegistry</code> and exposed to Groq.
        </p>
      </div>

      {error && (
        <div className="rounded-lg border border-red-200 dark:border-red-900 bg-red-50 dark:bg-red-950/40 px-4 py-3 text-sm text-red-700 dark:text-red-300">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {Array.from({ length: 6 }).map((_, i) => (
            <SkeletonCard key={i} />
          ))}
        </div>
      ) : tools.length === 0 ? (
        <EmptyState icon={Wrench} title="No tools registered" description="The backend returned no available tools." />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {tools.map((tool) => {
            const ops = TOOL_OPERATIONS[tool.name] || [];
            const testLink =
              tool.name === 'calculator'
                ? '/calculator'
                : tool.name === 'task_management'
                  ? '/tasks'
                  : '/chat';
            return (
              <div
                key={tool.name}
                className="flex flex-col rounded-xl border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-900 p-5"
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-zinc-100 dark:bg-zinc-800 text-zinc-700 dark:text-zinc-300">
                      <Wrench className="h-4 w-4" />
                    </div>
                    <h2 className="font-mono text-sm font-semibold">{tool.name}</h2>
                  </div>
                  <Badge variant="success">Active</Badge>
                </div>

                <p className="mt-3 flex-1 text-sm text-zinc-600 dark:text-zinc-400">{tool.description}</p>

                {ops.length > 0 && (
                  <div className="mt-4 flex flex-wrap gap-1.5">
                    {ops.map((op) => (
                      <Badge key={op} variant="neutral" className="font-mono text-[10px]">
                        {op}
                      </Badge>
                    ))}
                  </div>
                )}

                <div className="mt-4 pt-3 border-t border-zinc-100 dark:border-zinc-800">
                  <Link
                    to={testLink}
                    className="inline-flex items-center gap-1 text-xs font-medium text-zinc-900 dark:text-zinc-100 hover:underline"
                  >
                    {tool.name === 'calculator' ? 'Open Calculator' : tool.name === 'task_management' ? 'Open Tasks' : 'Try in AI Chat'}
                    <ArrowUpRight className="h-3.5 w-3.5" />
                  </Link>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
