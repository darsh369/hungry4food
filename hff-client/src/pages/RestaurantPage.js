import { useEffect, useMemo, useState } from 'react';
import { Alert, App, Button, Empty, Skeleton, Switch, Tag } from 'antd';
import { useDispatch, useSelector } from 'react-redux';
import { Link, useParams } from 'react-router-dom';
import FoodImage from 'components/FoodImage';
import VegMark from 'components/VegMark';
import QuantityControl from 'components/QuantityControl';
import { getMenu } from 'api/merchant';
import { errorMessage } from 'api/client';
import { addToCart, changeQty, clearCart, selectCart, selectCartCount, selectCartTotal } from 'store/cart';
import { selectUser } from 'store/auth';
import { hours, money } from 'utils/format';

const RestaurantPage = () => {
  const { id } = useParams();
  const dispatch = useDispatch();
  const { modal } = App.useApp();
  const user = useSelector(selectUser);
  const cart = useSelector(selectCart);
  const cartCount = useSelector(selectCartCount);
  const cartTotal = useSelector(selectCartTotal);
  const [menu, setMenu] = useState(null);
  const [error, setError] = useState(null);
  const [vegOnly, setVegOnly] = useState(false);

  useEffect(() => {
    setMenu(null);
    setError(null);
    getMenu(id)
      .then(setMenu)
      .catch((e) => setError(errorMessage(e)));
  }, [id]);

  const sections = useMemo(() => {
    if (!menu) return [];
    const groups = {};
    menu.products
      .filter((p) => !vegOnly || p.veg)
      .forEach((p) => {
        (groups[p.category] = groups[p.category] || []).push(p);
      });
    return Object.entries(groups);
  }, [menu, vegOnly]);

  if (error) return <Alert type="error" message={error} showIcon />;
  if (!menu) return <Skeleton active avatar paragraph={{ rows: 8 }} />;

  const { restaurant } = menu;
  const canOrder = !user || user.role === 'CUSTOMER';
  const cartIsHere = cart.restaurant?.id === restaurant.id;

  const add = (product) => {
    if (cart.restaurant && !cartIsHere) {
      modal.confirm({
        title: 'Start a new cart?',
        content: `Your cart has items from ${cart.restaurant.name}. Adding this will clear it.`,
        okText: 'Start new cart',
        onOk: () => {
          dispatch(clearCart());
          dispatch(addToCart(restaurant, product));
        },
      });
      return;
    }
    dispatch(addToCart(restaurant, product));
  };

  return (
    <div className="pb-24">
      <div className="flex flex-col md:flex-row gap-6 mb-6">
        <FoodImage
          src={restaurant.imageUrl}
          alt={restaurant.name}
          className="w-full md:w-72 h-48 rounded-xl text-4xl"
        />
        <div>
          <h1 className="text-3xl font-bold m-0">{restaurant.name}</h1>
          <div className="text-gray-500 mt-1">
            {restaurant.category} · {restaurant.address?.street}, {restaurant.address?.city}
          </div>
          <p className="mt-3 text-gray-700">{restaurant.description}</p>
          <div className="flex items-center gap-2">
            {restaurant.open ? <Tag color="green">Open now</Tag> : <Tag color="red">Closed</Tag>}
            <span className="text-sm text-gray-500">{hours(restaurant)}</span>
          </div>
        </div>
      </div>

      {!restaurant.open && (
        <Alert className="mb-4" type="warning" showIcon message="This restaurant is closed. You can browse the menu but not order." />
      )}

      <div className="flex items-center justify-between border-0 border-b border-solid border-gray-200 pb-2 mb-4">
        <h2 className="text-xl font-semibold m-0">Menu</h2>
        <label className="flex items-center gap-2 text-sm">
          <Switch size="small" checked={vegOnly} onChange={setVegOnly} /> Veg only
        </label>
      </div>

      {sections.length === 0 && <Empty description="No dishes to show" />}
      {sections.map(([category, products]) => (
        <section key={category} className="mb-6">
          <h3 className="text-lg font-semibold text-gray-700">{category}</h3>
          {products.map((p) => {
            const qty = cartIsHere ? cart.items[p.id]?.quantity || 0 : 0;
            return (
              <div
                key={p.id}
                className="flex items-center justify-between gap-4 py-3 border-0 border-b border-solid border-gray-100"
                data-testid="menu-item"
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2 font-medium">
                    <VegMark veg={p.veg} /> {p.name}
                  </div>
                  <div className="text-gray-800">{money(p.price)}</div>
                  {p.description && <div className="text-sm text-gray-500 mt-1">{p.description}</div>}
                </div>
                <div className="flex flex-col items-center gap-2 shrink-0">
                  {p.imageUrl && <FoodImage src={p.imageUrl} alt={p.name} className="w-24 h-20 rounded-lg" />}
                  {canOrder &&
                    restaurant.open &&
                    (qty > 0 ? (
                      <QuantityControl quantity={qty} onChange={(d) => dispatch(changeQty(p.id, d))} />
                    ) : (
                      <Button onClick={() => add(p)} data-testid="add-button">
                        Add
                      </Button>
                    ))}
                </div>
              </div>
            );
          })}
        </section>
      ))}

      {cartIsHere && cartCount > 0 && (
        <div className="fixed bottom-4 left-0 right-0 flex justify-center px-4 z-20">
          <Link to="/cart" className="w-full max-w-xl">
            <Button type="primary" size="large" block data-testid="view-cart">
              View cart · {cartCount} item{cartCount > 1 ? 's' : ''} · {money(cartTotal)}
            </Button>
          </Link>
        </div>
      )}
    </div>
  );
};

export default RestaurantPage;
