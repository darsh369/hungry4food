import { useEffect, useState } from 'react';
import { Alert, Card, Col, Row, Segmented, Skeleton, Statistic, Table } from 'antd';
import BarChart from 'components/BarChart';
import StatusTag from 'components/StatusTag';
import { getAdminStats } from 'api/orders';
import { errorMessage } from 'api/client';
import { money } from 'utils/format';

const shortDay = (iso) => new Date(`${iso}T00:00:00`).toLocaleDateString('en-IN', { day: 'numeric', month: 'short' });

const AdminDashboard = () => {
  const [days, setDays] = useState(14);
  const [stats, setStats] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    setStats(null);
    getAdminStats(days)
      .then(setStats)
      .catch((e) => setError(errorMessage(e)));
  }, [days]);

  if (error) return <Alert type="error" message={error} showIcon />;

  return (
    <div>
      <div className="flex items-center justify-between mb-4 flex-wrap gap-2">
        <h1 className="text-2xl font-bold m-0">Platform insights</h1>
        <Segmented
          value={days}
          onChange={setDays}
          options={[
            { label: '7 days', value: 7 },
            { label: '14 days', value: 14 },
            { label: '30 days', value: 30 },
          ]}
        />
      </div>
      {!stats ? (
        <Skeleton active />
      ) : (
        <>
          <Row gutter={[16, 16]}>
            <Col xs={12} md={6}>
              <Card>
                <Statistic title="Orders" value={stats.totalOrders} />
              </Card>
            </Col>
            <Col xs={12} md={6}>
              <Card>
                <Statistic title="Revenue" value={money(stats.totalRevenue)} />
              </Card>
            </Col>
            <Col xs={12} md={6}>
              <Card>
                <Statistic title="Avg. order value" value={money(stats.averageOrderValue)} />
              </Card>
            </Col>
            <Col xs={12} md={6}>
              <Card>
                <Statistic title="Customers who ordered" value={stats.customers} />
              </Card>
            </Col>
          </Row>

          <Row gutter={[16, 16]} className="mt-4">
            <Col xs={24} lg={12}>
              <Card title="Orders per day">
                <BarChart data={stats.daily.map((d) => ({ label: shortDay(d.day), value: d.orders }))} />
              </Card>
            </Col>
            <Col xs={24} lg={12}>
              <Card title="Revenue per day">
                <BarChart
                  color="#f97316"
                  format={money}
                  data={stats.daily.map((d) => ({ label: shortDay(d.day), value: Number(d.revenue) }))}
                />
              </Card>
            </Col>
          </Row>

          <Row gutter={[16, 16]} className="mt-4">
            <Col xs={24} lg={8}>
              <Card title="By city">
                <Table
                  size="small"
                  pagination={false}
                  rowKey="key"
                  dataSource={stats.byCity}
                  columns={[
                    { title: 'City', dataIndex: 'key' },
                    { title: 'Orders', dataIndex: 'orders' },
                    { title: 'Revenue', dataIndex: 'revenue', render: money },
                  ]}
                />
              </Card>
            </Col>
            <Col xs={24} lg={8}>
              <Card title="Top restaurants">
                <Table
                  size="small"
                  pagination={false}
                  rowKey="restaurantId"
                  dataSource={stats.topRestaurants}
                  columns={[
                    { title: 'Restaurant', dataIndex: 'restaurantName' },
                    { title: 'Orders', dataIndex: 'orderCount' },
                  ]}
                />
              </Card>
            </Col>
            <Col xs={24} lg={8}>
              <Card title="Orders by status">
                <Table
                  size="small"
                  pagination={false}
                  rowKey="key"
                  dataSource={stats.byStatus}
                  columns={[
                    { title: 'Status', dataIndex: 'key', render: (s) => <StatusTag status={s} /> },
                    { title: 'Orders', dataIndex: 'orders' },
                  ]}
                />
              </Card>
            </Col>
          </Row>
        </>
      )}
    </div>
  );
};

export default AdminDashboard;
