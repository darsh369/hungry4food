import { useEffect, useState } from 'react';
import { Button, Input, Segmented, Select, Switch } from 'antd';
import { SearchOutlined } from '@ant-design/icons';
import { useNavigate } from 'react-router-dom';

/** City + "restaurants or dishes" + query. Submits to /search. */
const SearchBar = ({ cities, city, onCityChange, initial = {} }) => {
  const navigate = useNavigate();
  const [mode, setMode] = useState(initial.mode || 'food');
  const [q, setQ] = useState(initial.q || '');
  const [veg, setVeg] = useState(Boolean(initial.veg));

  useEffect(() => {
    setQ(initial.q || '');
  }, [initial.q]);

  const submit = () => {
    if (!city) return;
    if (mode === 'food' && !q.trim()) return;
    const params = new URLSearchParams({ city, mode });
    if (q.trim()) params.set('q', q.trim());
    if (mode === 'food' && veg) params.set('veg', 'true');
    navigate(`/search?${params.toString()}`);
  };

  return (
    <div className="bg-white rounded-xl shadow-lg p-3 flex flex-col md:flex-row gap-2 md:items-center">
      <Select
        aria-label="City"
        value={city}
        onChange={onCityChange}
        options={cities.map((c) => ({ value: c, label: c }))}
        placeholder="City"
        className="md:w-44"
        size="large"
        data-testid="city-select"
      />
      <Segmented
        value={mode}
        onChange={setMode}
        options={[
          { label: 'Dishes', value: 'food' },
          { label: 'Restaurants', value: 'restaurants' },
        ]}
        size="large"
      />
      <Input
        size="large"
        value={q}
        onChange={(e) => setQ(e.target.value)}
        onPressEnter={submit}
        placeholder={mode === 'food' ? 'Search for biryani, dosa, pizza…' : 'Restaurant name (optional)'}
        maxLength={50}
        allowClear
        data-testid="search-input"
      />
      {mode === 'food' && (
        <label className="flex items-center gap-2 whitespace-nowrap text-sm">
          <Switch size="small" checked={veg} onChange={setVeg} /> Veg only
        </label>
      )}
      <Button type="primary" size="large" icon={<SearchOutlined />} onClick={submit} data-testid="search-button">
        Search
      </Button>
    </div>
  );
};

export default SearchBar;
