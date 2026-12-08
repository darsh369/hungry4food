import { useState } from 'react';
import { Alert, App, Button, Form, Input } from 'antd';
import { useNavigate, useSearchParams } from 'react-router-dom';
import AuthCard from 'components/AuthCard';
import { resetPassword } from 'api/auth';
import { errorMessage } from 'api/client';
import applyFieldErrors from 'utils/applyFieldErrors';
import { PASSWORD_RULE } from 'utils/format';

const ResetPassword = () => {
  const [params] = useSearchParams();
  const [form] = Form.useForm();
  const navigate = useNavigate();
  const { message } = App.useApp();
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);

  const submit = async ({ email, otp, newPassword }) => {
    setLoading(true);
    setError(null);
    try {
      await resetPassword({ email, otp, newPassword });
      message.success('Password updated. Please log in.');
      navigate('/login', { state: { email } });
    } catch (e) {
      if (!applyFieldErrors(form, e)) setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthCard
      title="Reset password"
      subtitle="If an account exists for this email, we've sent a 6-digit code. Enter it with your new password."
    >
      <Form form={form} layout="vertical" onFinish={submit} initialValues={{ email: params.get('email') }} requiredMark={false}>
        <Form.Item name="email" label="Email" rules={[{ required: true, type: 'email' }]}>
          <Input />
        </Form.Item>
        <Form.Item name="otp" label="Code" rules={[{ required: true, pattern: /^\d{6}$/, message: 'Enter the 6-digit code' }]}>
          <Input maxLength={6} inputMode="numeric" autoComplete="one-time-code" />
        </Form.Item>
        <Form.Item name="newPassword" label="New password" rules={[{ required: true }, PASSWORD_RULE]}>
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        {error && <Alert type="error" message={error} showIcon className="mb-4" />}
        <Button type="primary" htmlType="submit" block size="large" loading={loading}>
          Update password
        </Button>
      </Form>
    </AuthCard>
  );
};

export default ResetPassword;
