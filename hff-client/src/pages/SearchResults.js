import { useEffect, useState } from 'react';
import { Alert, Card, Col, Empty, List, Pagination, Row, Skeleton } from 'antd';
import { Link, useSearchParams } from 'react-router-dom';
import SearchBar from 'components/SearchBar';
import RestaurantCard from 'components/RestaurantCard';
import VegMark from 'components/VegMark';
import { searchFood, searchRestaurants } from 'api/search';
import { errorMessage } from 'api/client';
import useCity from 'utils/useCity';
import { money } from 'utils/format';

const PAGE_SIZE = 9;

const SearchResults = () => {
  const [params, setParams] = useSearchParams();
  const mode = params.get('mode') || 'food';
  const q = params.get('q') || '';
  const veg = params.get('veg') === 'true';
  const page = Number(params.get('page') || 0);
  const { cities, city, setCity } = useCity(params.get('city'));
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    const searchCity = params.get('city');
    if (!searchCity) return;
    setResult(null);
    setError(null);
    const call =
      mode === 'food'
        ? searchFood({ city: searchCity, q, veg, page, size: PAGE_SIZE })
        : searchRestaurants({ city: searchCity, q: q || undefined, page, size: PAGE_SIZE });
    call.then(setResult).catch((e) => setError(errorMessage(e)));
  }, [params, mode, q, veg, page]);

  const goToPage = (p) => {
    const next = new URLSearchParams(params);
    next.set('page', String(p - 1));
    setParams(next);
  };

  return (
    <div>
      <div className="mb-6">
        <SearchBar cities={cities} city={city} onCityChange={setCity} initial={{ mode, q, veg }} />
      </div>
      <h2 className="text-xl font-semibold">
        {mode === 'food' ? `“${q}” in ${params.get('city')}` : `Restaurants in ${params.get('city')}`}
        {veg && ' · veg only'}
      </h2>

      {error && <Alert type="error" message={error} showIcon />}
      {!result && !error && <Skeleton active />}
      {result && result.content.length === 0 && <Empty description="Nothing found. Try another search." />}

      {result && mode === 'restaurants' && (
        <Row gutter={[16, 16]}>
          {result.content.map((r) => (
            <Col xs={24} sm={12} md={8} key={r.id}>
              <RestaurantCard restaurant={r} />
            </Col>
          ))}
        </Row>
      )}

      {result && mode === 'food' && (
        <div className="flex flex-col gap-4">
          {result.content.map(({ restaurant, products }) => (
            <Card
              key={restaurant.id}
              title={
                <Link to={`/restaurants/${restaurant.id}`} className="text-inherit">
                  {restaurant.name}
                </Link>
              }
              extra={restaurant.open ? <span className="text-green-600">Open</span> : 'Closed'}
            >
              <List
                dataSource={products}
                renderItem={(p) => (
                  <List.Item extra={money(p.price)}>
                    <span className="flex items-center gap-2">
                      <VegMark veg={p.veg} /> {p.name}
                    </span>
                  </List.Item>
                )}
              />
              <Link to={`/restaurants/${restaurant.id}`}>View full menu →</Link>
            </Card>
          ))}
        </div>
      )}

      {result && result.totalPages > 1 && (
        <div className="flex justify-center mt-6">
          <Pagination
            current={result.page + 1}
            pageSize={result.size}
            total={result.totalElements}
            onChange={goToPage}
            showSizeChanger={false}
          />
        </div>
      )}
    </div>
  );
};

export default SearchResults;
