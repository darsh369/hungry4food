/** The standard Indian veg / non-veg square. */
const VegMark = ({ veg }) => (
  <span
    title={veg ? 'Vegetarian' : 'Non-vegetarian'}
    aria-label={veg ? 'Vegetarian' : 'Non-vegetarian'}
    className={`inline-flex items-center justify-center w-3.5 h-3.5 border-2 border-solid rounded-sm ${
      veg ? 'border-green-600' : 'border-red-700'
    }`}
  >
    <span className={`block w-1.5 h-1.5 rounded-full ${veg ? 'bg-green-600' : 'bg-red-700'}`} />
  </span>
);

export default VegMark;
