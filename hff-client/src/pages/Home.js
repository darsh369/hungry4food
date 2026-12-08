import { useEffect, useState } from 'react';
import { Alert, Col, Empty, Row, Skeleton, Tag } from 'antd';
import { FireOutlined } from '@ant-design/icons';
import SearchBar from 'components/SearchBar';
import RestaurantCard from 'components/RestaurantCard';
import { getTrending } from 'api/search';
import { errorMessage } from 'api/client';
import useCity from 'utils/useCity';

const Home = () => {
  const { cities, city, setCity } = useCity();
  const [trending, setTrending] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (!city) return;
    setTrending(null);
    setError(null);
    getTrending(city)
      .then(setTrending)
      .catch((e) => setError(errorMessage(e)));
  }, [city]);

  return (
    <div>
      <section className="rounded-2xl bg-gradient-to-br from-brand to-orange-500 text-white px-6 py-12 md:py-16 mb-8">
        <h1 className="text-4xl md:text-6xl font-extrabold font-poppins m-0 leading-tight">Hungry for food?</h1>
        <p className="text-lg opacity-90 mt-2 mb-6">Order from the best restaurants in your city.</p>
        <SearchBar cities={cities} city={city} onCityChange={setCity} />
      </section>

      <h2 className="text-2xl font-bold flex items-center gap-2">
        <FireOutlined className="text-brand" />
        {trending?.source === 'orders' ? `Trending in ${city} this week` : `Restaurants in ${city || '…'}`}
      </h2>
      {error && <Alert type="error" message={error} showIcon className="mb-4" />}
      {!trending && !error && <Skeleton active />}
      {trending && trending.restaurants.length === 0 && <Empty description="No restaurants in this city yet" />}
      <Row gutter={[16, 16]}>
        {trending?.restaurants.map(({ restaurant, orderCount }) => (
          <Col xs={24} sm={12} md={8} key={restaurant.id}>
            <RestaurantCard
              restaurant={restaurant}
              badge={orderCount > 0 ? <Tag color="volcano">{orderCount} orders this week</Tag> : null}
            />
          </Col>
        ))}
      </Row>
    </div>
  );
};

export default Home;
