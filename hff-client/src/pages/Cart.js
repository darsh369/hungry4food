import { useState } from 'react';
import { Alert, App, Button, Card, Divider, Empty, Form, Input, Radio } from 'antd';
import { useDispatch, useSelector } from 'react-redux';
import { Link, useNavigate } from 'react-router-dom';
import QuantityControl from 'components/QuantityControl';
import VegMark from 'components/VegMark';
import { placeOrder } from 'api/orders';
import { errorMessage } from 'api/client';
import { changeQty, clearCart, deliveryFeeFor, FREE_DELIVERY_ABOVE, selectCart, selectCartTotal } from 'store/cart';
import { selectUser } from 'store/auth';
import { money } from 'utils/format';

const Cart = () => {
  const cart = useSelector(selectCart);
  const itemsTotal = useSelector(selectCartTotal);
  const user = useSelector(selectUser);
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { message } = App.useApp();
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

  const items = Object.values(cart.items);
  if (items.length === 0) {
    return (
      <Empty description="Your cart is empty" className="py-16">
        <Link to="/">
          <Button type="primary">Find food</Button>
        </Link>
      </Empty>
    );
  }

  const fee = deliveryFeeFor(itemsTotal);

  const submit = async (values) => {
    setSubmitting(true);
    setError(null);
    try {
      const order = await placeOrder({
        restaurantId: cart.restaurant.id,
        items: items.map((i) => ({ productId: i.productId, quantity: i.quantity })),
        deliveryAddress: values.deliveryAddress,
        paymentMethod: values.paymentMethod,
      });
      dispatch(clearCart());
      message.success('Order created');
      navigate(`/orders/${order.id}`);
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="grid md:grid-cols-5 gap-6">
      <Card className="md:col-span-3" title={`Your order from ${cart.restaurant.name}`}>
        {items.map((i) => (
          <div key={i.productId} className="flex items-center justify-between gap-3 py-2" data-testid="cart-item">
            <span className="flex items-center gap-2 min-w-0">
              <VegMark veg={i.veg} />
              <span className="truncate">{i.name}</span>
            </span>
            <span className="flex items-center gap-4">
              <QuantityControl quantity={i.quantity} onChange={(d) => dispatch(changeQty(i.productId, d))} />
              <span className="w-20 text-right">{money(i.price * i.quantity)}</span>
            </span>
          </div>
        ))}
        <Divider />
        <div className="flex justify-between">
          <span>Item total</span>
          <span>{money(itemsTotal)}</span>
        </div>
        <div className="flex justify-between">
          <span>Delivery fee</span>
          <span>{fee === 0 ? 'Free' : money(fee)}</span>
        </div>
        {fee > 0 && (
          <div className="text-xs text-gray-500">Add {money(FREE_DELIVERY_ABOVE - itemsTotal)} more for free delivery</div>
        )}
        <Divider />
        <div className="flex justify-between text-lg font-semibold">
          <span>To pay</span>
          <span data-testid="cart-total">{money(itemsTotal + fee)}</span>
        </div>
        <div className="text-xs text-gray-400 mt-1">Final prices are confirmed by the restaurant when you place the order.</div>
      </Card>

      <Card className="md:col-span-2" title="Delivery & payment">
        {!user && (
          <div>
            <p>Log in to place your order. Your cart will be kept.</p>
            <Button type="primary" block onClick={() => navigate('/login', { state: { from: '/cart' } })}>
              Log in
            </Button>
          </div>
        )}
        {user && user.role !== 'CUSTOMER' && (
          <Alert type="info" showIcon message="Only customer accounts can place orders." />
        )}
        {user?.role === 'CUSTOMER' && (
          <Form layout="vertical" onFinish={submit} initialValues={{ paymentMethod: 'UPI' }}>
            <Form.Item
              name="deliveryAddress"
              label="Delivery address"
              rules={[{ required: true, message: 'Where should we deliver?' }, { max: 300 }]}
            >
              <Input.TextArea rows={3} placeholder="Flat, street, area, landmark" data-testid="address-input" />
            </Form.Item>
            <Form.Item name="paymentMethod" label="Payment">
              <Radio.Group>
                <Radio value="UPI">UPI</Radio>
                <Radio value="CARD">Card</Radio>
                <Radio value="CASH_ON_DELIVERY">Cash on delivery</Radio>
              </Radio.Group>
            </Form.Item>
            {error && <Alert type="error" message={error} showIcon className="mb-3" />}
            <Button type="primary" htmlType="submit" block size="large" loading={submitting} data-testid="place-order">
              Place order
            </Button>
          </Form>
        )}
      </Card>
    </div>
  );
};

export default Cart;
