import { Card, Tag } from 'antd';
import { Link } from 'react-router-dom';
import FoodImage from './FoodImage';
import { hours } from 'utils/format';

const RestaurantCard = ({ restaurant, badge }) => (
  <Link to={`/restaurants/${restaurant.id}`} className="no-underline">
    <Card
      hoverable
      cover={<FoodImage src={restaurant.imageUrl} alt={restaurant.name} className="h-40 w-full text-3xl" />}
      styles={{ body: { padding: 14 } }}
    >
      <div className="flex items-start justify-between gap-2">
        <div className="min-w-0">
          <div className="font-semibold text-base truncate">{restaurant.name}</div>
          <div className="text-gray-500 text-sm truncate">
            {restaurant.category} · {restaurant.address?.city}
          </div>
        </div>
        {restaurant.open ? <Tag color="green">Open</Tag> : <Tag>Closed</Tag>}
      </div>
      <div className="mt-2 flex items-center justify-between text-xs text-gray-500">
        <span>{hours(restaurant)}</span>
        {badge}
      </div>
    </Card>
  </Link>
);

export default RestaurantCard;
