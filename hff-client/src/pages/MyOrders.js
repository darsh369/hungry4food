import { useEffect, useState } from 'react';
import { Alert, Button, Empty, List, Pagination, Skeleton } from 'antd';
import { Link } from 'react-router-dom';
import StatusTag from 'components/StatusTag';
import { getMyOrders } from 'api/orders';
import { errorMessage } from 'api/client';
import { dateTime, money } from 'utils/format';

const MyOrders = () => {
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    setData(null);
    getMyOrders(page)
      .then(setData)
      .catch((e) => setError(errorMessage(e)));
  }, [page]);

  if (error) return <Alert type="error" message={error} showIcon />;
  if (!data) return <Skeleton active />;

  return (
    <div>
      <h1 className="text-2xl font-bold">My orders</h1>
      {data.content.length === 0 ? (
        <Empty description="No orders yet">
          <Link to="/">
            <Button type="primary">Order something</Button>
          </Link>
        </Empty>
      ) : (
        <List
          bordered
          dataSource={data.content}
          renderItem={(o) => (
            <List.Item
              actions={[
                <Link key="view" to={`/orders/${o.id}`}>
                  View
                </Link>,
              ]}
            >
              <List.Item.Meta
                title={
                  <span className="flex items-center gap-2">
                    {o.restaurantName} <StatusTag status={o.status} />
                  </span>
                }
                description={`${dateTime(o.createdAt)} · ${o.items.map((i) => `${i.quantity} × ${i.name}`).join(', ')}`}
              />
              <div className="font-semibold">{money(o.totalAmount)}</div>
            </List.Item>
          )}
        />
      )}
      {data.totalPages > 1 && (
        <div className="flex justify-center mt-4">
          <Pagination current={page + 1} total={data.totalElements} pageSize={data.size} onChange={(p) => setPage(p - 1)} />
        </div>
      )}
    </div>
  );
};

export default MyOrders;
