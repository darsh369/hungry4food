import { useCallback, useEffect, useState } from 'react';
import { Alert, App, Button, Card, Col, Empty, Row, Segmented, Skeleton, Space } from 'antd';
import { Link } from 'react-router-dom';
import StatusTag from 'components/StatusTag';
import { getRestaurantOrders, updateOrderStatus } from 'api/orders';
import { errorMessage } from 'api/client';
import { dateTime, MERCHANT_ACTIONS, money, PAYMENT_LABELS } from 'utils/format';

const MerchantOrders = () => {
  const { message } = App.useApp();
  const [scope, setScope] = useState('active');
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(() => {
    getRestaurantOrders(scope)
      .then((d) => {
        setData(d);
        setError(null);
      })
      .catch((e) => setError(errorMessage(e)));
  }, [scope]);

  useEffect(() => {
    setData(null);
    load();
    if (scope !== 'active') return undefined;
    // New orders appear without refreshing the page.
    const t = setInterval(load, 15000);
    return () => clearInterval(t);
  }, [scope, load]);

  const move = async (order, status) => {
    setBusyId(order.id);
    try {
      await updateOrderStatus(order.id, status);
      load();
    } catch (e) {
      message.error(errorMessage(e));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div>
      <div className="flex items-center justify-between mb-4 flex-wrap gap-2">
        <h1 className="text-2xl font-bold m-0">Orders</h1>
        <Segmented
          value={scope}
          onChange={setScope}
          options={[
            { label: 'Active', value: 'active' },
            { label: 'All', value: 'all' },
          ]}
        />
      </div>
      {error && (
        <Alert
          type="error"
          showIcon
          message={error}
          description={<Link to="/merchant/restaurant">Have you registered your restaurant?</Link>}
        />
      )}
      {!data && !error && <Skeleton active />}
      {data && data.content.length === 0 && (
        <Empty description={scope === 'active' ? 'No active orders right now' : 'No orders yet'} />
      )}
      <Row gutter={[16, 16]}>
        {data?.content.map((o) => (
          <Col xs={24} md={12} key={o.id}>
            <Card
              title={
                <Link to={`/orders/${o.id}`} className="text-inherit">
                  #{o.id.slice(0, 8)}
                </Link>
              }
              extra={<StatusTag status={o.status} />}
              data-testid="merchant-order"
            >
              <div className="text-sm text-gray-500 mb-2">
                {dateTime(o.createdAt)} · {PAYMENT_LABELS[o.paymentMethod]} {o.paid ? '(paid)' : ''}
              </div>
              {o.items.map((i) => (
                <div key={i.productId}>
                  {i.quantity} × {i.name}
                </div>
              ))}
              <div className="font-semibold mt-2">{money(o.totalAmount)}</div>
              <div className="text-sm text-gray-600 mt-1">{o.deliveryAddress}</div>
              {o.merchantNextStatuses.length > 0 && (
                <Space className="mt-3" wrap>
                  {o.merchantNextStatuses.map((s) => (
                    <Button
                      key={s}
                      size="small"
                      type={s === 'CANCELLED' ? 'default' : 'primary'}
                      danger={s === 'CANCELLED'}
                      loading={busyId === o.id}
                      onClick={() => move(o, s)}
                    >
                      {MERCHANT_ACTIONS[s]}
                    </Button>
                  ))}
                </Space>
              )}
            </Card>
          </Col>
        ))}
      </Row>
    </div>
  );
};

export default MerchantOrders;
