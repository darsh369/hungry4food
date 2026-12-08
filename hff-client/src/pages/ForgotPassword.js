import { useState } from 'react';
import { Alert, Button, Form, Input } from 'antd';
import { Link, useNavigate } from 'react-router-dom';
import AuthCard from 'components/AuthCard';
import { forgotPassword } from 'api/auth';
import { errorMessage } from 'api/client';

const ForgotPassword = () => {
  const navigate = useNavigate();
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);

  const submit = async ({ email }) => {
    setLoading(true);
    setError(null);
    try {
      await forgotPassword(email);
      navigate(`/reset-password?email=${encodeURIComponent(email)}`);
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthCard title="Forgot password" subtitle="We'll email you a code to reset it.">
      <Form layout="vertical" onFinish={submit} requiredMark={false}>
        <Form.Item name="email" label="Email" rules={[{ required: true, type: 'email' }]}>
          <Input autoComplete="email" />
        </Form.Item>
        {error && <Alert type="error" message={error} showIcon className="mb-4" />}
        <Button type="primary" htmlType="submit" block size="large" loading={loading}>
          Send code
        </Button>
      </Form>
      <div className="mt-4 text-sm">
        <Link to="/login">Back to log in</Link>
      </div>
    </AuthCard>
  );
};

export default ForgotPassword;
