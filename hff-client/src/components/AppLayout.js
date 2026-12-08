import { Badge, Button, Dropdown, Layout } from 'antd';
import { ShoppingCartOutlined, UserOutlined } from '@ant-design/icons';
import { useDispatch, useSelector } from 'react-redux';
import { Link, Outlet, useNavigate } from 'react-router-dom';
import { logout, selectUser } from 'store/auth';
import { selectCartCount } from 'store/cart';

const { Header, Content, Footer } = Layout;

const menuFor = (role) => {
  if (role === 'MERCHANT') {
    return [
      { key: '/merchant/orders', label: 'Incoming orders' },
      { key: '/merchant/menu', label: 'Menu' },
      { key: '/merchant/restaurant', label: 'Restaurant profile' },
    ];
  }
  if (role === 'ADMIN') return [{ key: '/admin', label: 'Dashboard' }];
  return [{ key: '/orders', label: 'My orders' }];
};

const AppLayout = () => {
  const user = useSelector(selectUser);
  const cartCount = useSelector(selectCartCount);
  const dispatch = useDispatch();
  const navigate = useNavigate();

  const items = user
    ? [...menuFor(user.role), { type: 'divider' }, { key: 'logout', label: 'Log out', danger: true }]
    : [];

  const onMenu = async ({ key }) => {
    if (key === 'logout') {
      await dispatch(logout());
      navigate('/');
    } else {
      navigate(key);
    }
  };

  return (
    <Layout className="min-h-screen bg-white">
      <Header className="bg-white border-0 border-b border-solid border-gray-100 px-4 md:px-8 flex items-center justify-between sticky top-0 z-10">
        <Link to="/" className="text-2xl font-extrabold font-poppins text-brand no-underline" data-testid="logo">
          HFF
        </Link>
        <div className="flex items-center gap-3">
          {(!user || user.role === 'CUSTOMER') && (
            <Link to="/cart" aria-label="Cart" data-testid="cart-link">
              <Badge count={cartCount} size="small">
                <ShoppingCartOutlined className="text-2xl text-gray-700" />
              </Badge>
            </Link>
          )}
          {user ? (
            <Dropdown menu={{ items, onClick: onMenu }} trigger={['click']}>
              <Button icon={<UserOutlined />} data-testid="user-menu">
                {user.firstName || user.email}
              </Button>
            </Dropdown>
          ) : (
            <>
              <Link to="/login">
                <Button type="text">Log in</Button>
              </Link>
              <Link to="/signup">
                <Button type="primary">Sign up</Button>
              </Link>
            </>
          )}
        </div>
      </Header>
      <Content className="px-4 md:px-8 py-6 max-w-6xl w-full mx-auto">
        <Outlet />
      </Content>
      <Footer className="text-center text-gray-500 bg-gray-50">
        Hungry 4 Food · <Link to="/partner">Partner with us</Link>
      </Footer>
    </Layout>
  );
};

export default AppLayout;
