import { useState } from 'react';
import { Alert, Button, Form, Input } from 'antd';
import { useDispatch } from 'react-redux';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import AuthCard from 'components/AuthCard';
import { login } from 'store/auth';
import { errorMessage } from 'api/client';

const homeFor = (role) => ({ MERCHANT: '/merchant/orders', ADMIN: '/admin' })[role] || '/';

const Login = () => {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const location = useLocation();
  const [error, setError] = useState(null);
  const [unverifiedEmail, setUnverifiedEmail] = useState(null);
  const [loading, setLoading] = useState(false);

  const submit = async ({ email, password }) => {
    setLoading(true);
    setError(null);
    setUnverifiedEmail(null);
    try {
      const user = await dispatch(login(email, password));
      navigate(location.state?.from || homeFor(user.role), { replace: true });
    } catch (e) {
      if (e.response?.data?.code === 'ACCOUNT_NOT_VERIFIED') setUnverifiedEmail(email);
      setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthCard title="Log in" subtitle="Welcome back!">
      <Form layout="vertical" onFinish={submit} initialValues={{ email: location.state?.email }} requiredMark={false}>
        <Form.Item name="email" label="Email" rules={[{ required: true, type: 'email', message: 'Enter a valid email' }]}>
          <Input autoComplete="email" data-testid="email-input" />
        </Form.Item>
        <Form.Item name="password" label="Password" rules={[{ required: true, message: 'Enter your password' }]}>
          <Input.Password autoComplete="current-password" data-testid="password-input" />
        </Form.Item>
        {error && (
          <Alert
            type="error"
            showIcon
            className="mb-4"
            message={error}
            description={
              unverifiedEmail && <Link to={`/verify?email=${encodeURIComponent(unverifiedEmail)}`}>Verify your email</Link>
            }
            data-testid="login-error"
          />
        )}
        <Button type="primary" htmlType="submit" block size="large" loading={loading} data-testid="login-button">
          Log in
        </Button>
      </Form>
      <div className="flex justify-between mt-4 text-sm">
        <Link to="/forgot-password">Forgot password?</Link>
        <Link to="/signup">Create an account</Link>
      </div>
    </AuthCard>
  );
};

export default Login;
