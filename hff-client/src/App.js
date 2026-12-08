import { lazy, Suspense, useEffect } from 'react';
import { Spin } from 'antd';
import { useDispatch } from 'react-redux';
import { Route, Routes } from 'react-router-dom';
import AppLayout from 'components/AppLayout';
import RequireRole from 'components/RequireRole';
import { restoreSession } from 'store/auth';
import Home from 'pages/Home';
import Login from 'pages/Login';
import Signup from 'pages/Signup';
import VerifyOtp from 'pages/VerifyOtp';
import ForgotPassword from 'pages/ForgotPassword';
import ResetPassword from 'pages/ResetPassword';
import SearchResults from 'pages/SearchResults';
import RestaurantPage from 'pages/RestaurantPage';
import Cart from 'pages/Cart';
import NotFound from 'pages/NotFound';

// Role-specific areas are loaded only when needed.
const MyOrders = lazy(() => import('pages/MyOrders'));
const OrderDetail = lazy(() => import('pages/OrderDetail'));
const MerchantRestaurant = lazy(() => import('pages/merchant/MerchantRestaurant'));
const MerchantMenu = lazy(() => import('pages/merchant/MerchantMenu'));
const MerchantOrders = lazy(() => import('pages/merchant/MerchantOrders'));
const AdminDashboard = lazy(() => import('pages/admin/AdminDashboard'));

const Loading = () => (
  <div className="flex justify-center py-24">
    <Spin size="large" />
  </div>
);

const App = () => {
  const dispatch = useDispatch();
  useEffect(() => {
    dispatch(restoreSession());
  }, [dispatch]);

  return (
    <Suspense fallback={<Loading />}>
      <Routes>
        <Route element={<AppLayout />}>
          <Route path="/" element={<Home />} />
          <Route path="/search" element={<SearchResults />} />
          <Route path="/restaurants/:id" element={<RestaurantPage />} />
          <Route path="/cart" element={<Cart />} />
          <Route path="/login" element={<Login />} />
          <Route path="/signup" element={<Signup role="CUSTOMER" />} />
          <Route path="/partner" element={<Signup role="MERCHANT" />} />
          <Route path="/verify" element={<VerifyOtp />} />
          <Route path="/forgot-password" element={<ForgotPassword />} />
          <Route path="/reset-password" element={<ResetPassword />} />

          <Route element={<RequireRole roles={['CUSTOMER']} />}>
            <Route path="/orders" element={<MyOrders />} />
          </Route>
          <Route element={<RequireRole roles={['CUSTOMER', 'MERCHANT', 'ADMIN']} />}>
            <Route path="/orders/:id" element={<OrderDetail />} />
          </Route>
          <Route element={<RequireRole roles={['MERCHANT']} />}>
            <Route path="/merchant/restaurant" element={<MerchantRestaurant />} />
            <Route path="/merchant/menu" element={<MerchantMenu />} />
            <Route path="/merchant/orders" element={<MerchantOrders />} />
          </Route>
          <Route element={<RequireRole roles={['ADMIN']} />}>
            <Route path="/admin" element={<AdminDashboard />} />
          </Route>
          <Route path="*" element={<NotFound />} />
        </Route>
      </Routes>
    </Suspense>
  );
};

export default App;
