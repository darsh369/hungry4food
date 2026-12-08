import { useCallback, useEffect, useState } from 'react';
import { Alert, App, Button, Card, Descriptions, Divider, Skeleton, Space, Steps } from 'antd';
import { useSelector } from 'react-redux';
import { Link, useParams } from 'react-router-dom';
import StatusTag from 'components/StatusTag';
import VegMark from 'components/VegMark';
import { cancelOrder, getOrder, payOrder, updateOrderStatus } from 'api/orders';
import { errorMessage } from 'api/client';
import { selectUser } from 'store/auth';
import { dateTime, MERCHANT_ACTIONS, money, PAYMENT_LABELS } from 'utils/format';

const FLOW = ['PLACED', 'ACCEPTED', 'PREPARING', 'OUT_FOR_DELIVERY', 'DELIVERED'];
const FLOW_TITLES = ['Placed', 'Accepted', 'Preparing', 'On the way', 'Delivered'];
const LIVE = ['PENDING_PAYMENT', 'PLACED', 'ACCEPTED', 'PREPARING', 'OUT_FOR_DELIVERY'];

const OrderDetail = () => {
  const { id } = useParams();
  const user = useSelector(selectUser);
  const { message, modal } = App.useApp();
  const [order, setOrder] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(
    () =>
      getOrder(id)
        .then(setOrder)
        .catch((e) => setError(errorMessage(e))),
    [id],
  );

  useEffect(() => {
    load();
  }, [load]);

  // Poll while the order is still moving, so status changes show up without a reload.
  useEffect(() => {
    if (!order || !LIVE.includes(order.status)) return undefined;
    const t = setInterval(load, 15000);
    return () => clearInterval(t);
  }, [order, load]);

  const run = async (action, success) => {
    setBusy(true);
    try {
      setOrder(await action());
      if (success) message.success(success);
    } catch (e) {
      message.error(errorMessage(e));
      load();
    } finally {
      setBusy(false);
    }
  };

  if (error) return <Alert type="error" message={error} showIcon />;
  if (!order) return <Skeleton active />;

  const isCustomer = user?.role === 'CUSTOMER';
  const isMerchant = user?.role === 'MERCHANT';
  const step = FLOW.indexOf(order.status);

  return (
    <div className="max-w-3xl mx-auto">
      <div className="flex items-center justify-between flex-wrap gap-2">
        <h1 className="text-2xl font-bold m-0">Order from {order.restaurantName}</h1>
        <StatusTag status={order.status} />
      </div>
      <div className="text-gray-500 text-sm mb-4">
        #{order.id.slice(0, 8)} · {dateTime(order.createdAt)}
      </div>

      {order.status !== 'CANCELLED' && order.status !== 'PENDING_PAYMENT' && (
        <Card className="mb-4">
          <Steps size="small" current={step} items={FLOW_TITLES.map((title) => ({ title }))} responsive />
        </Card>
      )}

      {order.status === 'PENDING_PAYMENT' && isCustomer && (
        <Card className="mb-4" title={`Pay ${money(order.totalAmount)} by ${PAYMENT_LABELS[order.paymentMethod]}`}>
          <p className="text-gray-600">
            This project uses a <b>simulated payment gateway</b> - no real money moves. Unpaid orders are cancelled after 15
            minutes.
          </p>
          <Space wrap>
            <Button
              type="primary"
              size="large"
              loading={busy}
              data-testid="pay-button"
              onClick={() => run(() => payOrder(order.id), 'Payment successful - order sent to the restaurant')}
            >
              Pay {money(order.totalAmount)}
            </Button>
            <Button disabled={busy} onClick={() => run(() => payOrder(order.id, true))}>
              Simulate a failed payment
            </Button>
          </Space>
        </Card>
      )}

      {isMerchant && order.merchantNextStatuses.length > 0 && (
        <Card className="mb-4" title="Update order">
          <Space wrap>
            {order.merchantNextStatuses.map((s) => (
              <Button
                key={s}
                type={s === 'CANCELLED' ? 'default' : 'primary'}
                danger={s === 'CANCELLED'}
                loading={busy}
                onClick={() => run(() => updateOrderStatus(order.id, s), 'Order updated')}
              >
                {MERCHANT_ACTIONS[s]}
              </Button>
            ))}
          </Space>
        </Card>
      )}

      <Card title="Items">
        {order.items.map((i) => (
          <div key={i.productId} className="flex justify-between py-1">
            <span className="flex items-center gap-2">
              <VegMark veg={i.veg} /> {i.quantity} × {i.name}
            </span>
            <span>{money(i.lineTotal)}</span>
          </div>
        ))}
        <Divider className="my-3" />
        <div className="flex justify-between">
          <span>Item total</span>
          <span>{money(order.itemsTotal)}</span>
        </div>
        <div className="flex justify-between">
          <span>Delivery fee</span>
          <span>{Number(order.deliveryFee) === 0 ? 'Free' : money(order.deliveryFee)}</span>
        </div>
        <div className="flex justify-between font-semibold text-lg mt-2">
          <span>Total</span>
          <span>{money(order.totalAmount)}</span>
        </div>
      </Card>

      <Descriptions className="mt-4" bordered size="small" column={1}>
        <Descriptions.Item label="Deliver to">{order.deliveryAddress}</Descriptions.Item>
        <Descriptions.Item label="Payment">
          {PAYMENT_LABELS[order.paymentMethod]} · {order.paid ? 'Paid' : 'Not paid'}
        </Descriptions.Item>
        {isMerchant && <Descriptions.Item label="Customer">{order.customerEmail}</Descriptions.Item>}
      </Descriptions>

      <div className="flex justify-between mt-4">
        <Link to={isMerchant ? '/merchant/orders' : '/orders'}>← Back to orders</Link>
        {isCustomer && order.cancellableByCustomer && (
          <Button
            danger
            disabled={busy}
            onClick={() =>
              modal.confirm({
                title: 'Cancel this order?',
                content: order.paid ? 'Your payment will be refunded.' : undefined,
                okText: 'Cancel order',
                okButtonProps: { danger: true },
                onOk: () => run(() => cancelOrder(order.id), 'Order cancelled'),
              })
            }
          >
            Cancel order
          </Button>
        )}
      </div>
    </div>
  );
};

export default OrderDetail;
