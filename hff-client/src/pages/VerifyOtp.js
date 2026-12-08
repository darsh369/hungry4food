import { useState } from 'react';
import { Alert, App, Button, Form, Input } from 'antd';
import { useNavigate, useSearchParams } from 'react-router-dom';
import AuthCard from 'components/AuthCard';
import useCountdown from 'components/useCountdown';
import { resendOtp, verifyOtp } from 'api/auth';
import { errorMessage } from 'api/client';

const VerifyOtp = () => {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const { message } = App.useApp();
  const [email, setEmail] = useState(params.get('email') || '');
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);
  const [cooldown, setCooldown] = useCountdown(60);

  const submit = async ({ otp }) => {
    setLoading(true);
    setError(null);
    try {
      await verifyOtp(email, otp);
      message.success('Email verified. Please log in.');
      navigate('/login', { state: { email } });
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  };

  const resend = async () => {
    try {
      const res = await resendOtp(email);
      message.info(res.message);
      setCooldown(60);
    } catch (e) {
      setError(errorMessage(e));
    }
  };

  return (
    <AuthCard title="Verify your email" subtitle={`We sent a 6-digit code to ${email || 'your email'}. It expires in 5 minutes.`}>
      <Form layout="vertical" onFinish={submit} requiredMark={false}>
        {!params.get('email') && (
          <Form.Item label="Email" required>
            <Input value={email} onChange={(e) => setEmail(e.target.value)} />
          </Form.Item>
        )}
        <Form.Item
          name="otp"
          label="Code"
          rules={[{ required: true, pattern: /^\d{6}$/, message: 'Enter the 6-digit code' }]}
        >
          <Input
            maxLength={6}
            inputMode="numeric"
            autoComplete="one-time-code"
            className="tracking-[0.5em] text-center text-lg"
            data-testid="otp-input"
          />
        </Form.Item>
        {error && <Alert type="error" message={error} showIcon className="mb-4" />}
        <Button type="primary" htmlType="submit" block size="large" loading={loading}>
          Verify
        </Button>
      </Form>
      <Button type="link" className="mt-2 px-0" disabled={cooldown > 0 || !email} onClick={resend}>
        {cooldown > 0 ? `Resend code in ${cooldown}s` : 'Resend code'}
      </Button>
    </AuthCard>
  );
};

export default VerifyOtp;
