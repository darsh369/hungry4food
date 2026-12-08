/**
 * A small dependency-free SVG bar chart.
 * data: [{ label, value }]; format: value -> string for the tooltip and axis.
 */
const BarChart = ({ data, height = 200, format = (v) => String(v), color = '#BC2A4D' }) => {
  if (!data?.length) return <div className="text-gray-400 text-sm">No data yet</div>;
  const max = Math.max(...data.map((d) => d.value), 1);
  const barWidth = 100 / data.length;
  return (
    <div>
      <svg viewBox={`0 0 100 ${height / 4}`} preserveAspectRatio="none" className="w-full" style={{ height }} role="img">
        {data.map((d, i) => {
          const h = (d.value / max) * (height / 4 - 2);
          return (
            <rect
              key={d.label}
              x={i * barWidth + barWidth * 0.15}
              y={height / 4 - h}
              width={barWidth * 0.7}
              height={h}
              rx="0.6"
              fill={color}
            >
              <title>{`${d.label}: ${format(d.value)}`}</title>
            </rect>
          );
        })}
      </svg>
      <div className="flex text-[10px] text-gray-500 mt-1">
        {data.map((d, i) => (
          <div key={d.label} style={{ width: `${barWidth}%` }} className="text-center truncate">
            {data.length > 10 && i % 2 === 1 ? '' : d.label}
          </div>
        ))}
      </div>
    </div>
  );
};

export default BarChart;
