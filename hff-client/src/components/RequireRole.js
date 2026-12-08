import { Spin } from 'antd';
import { useSelector } from 'react-redux';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { selectAuthReady, selectUser } from 'store/auth';

/** Route guard. The server checks roles too - this only keeps people out of screens they can't use. */
const RequireRole = ({ roles }) => {
  const ready = useSelector(selectAuthReady);
  const user = useSelector(selectUser);
  const location = useLocation();

  if (!ready) {
    return (
      <div className="flex justify-center py-24">
        <Spin size="large" />
      </div>
    );
  }
  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />;
  }
  if (roles && !roles.includes(user.role)) {
    return <Navigate to="/" replace />;
  }
  return <Outlet />;
};

export default RequireRole;
