import { useState } from 'react';
import { Alert, Button, Col, Form, Input, Row } from 'antd';
import { Link, useNavigate } from 'react-router-dom';
import AuthCard from 'components/AuthCard';
import { registerCustomer, registerMerchant } from 'api/auth';
import { errorMessage } from 'api/client';
import applyFieldErrors from 'utils/applyFieldErrors';
import { PASSWORD_RULE, PHONE_RULE } from 'utils/format';

/** Customer sign-up at /signup, restaurant partner sign-up at /partner. The role is decided by the endpoint. */
const Signup = ({ role }) => {
  const [form] = Form.useForm();
  const navigate = useNavigate();
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);
  const isMerchant = role === 'MERCHANT';

  const submit = async ({ confirm, ...values }) => {
    setLoading(true);
    setError(null);
    try {
      await (isMerchant ? registerMerchant(values) : registerCustomer(values));
      navigate(`/verify?email=${encodeURIComponent(values.email)}`);
    } catch (e) {
      if (!applyFieldErrors(form, e)) setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthCard
      title={isMerchant ? 'Partner with us' : 'Create your account'}
      subtitle={
        isMerchant
          ? 'Register as a restaurant owner. After verifying your email you can add your restaurant and menu.'
          : 'Order from restaurants near you.'
      }
    >
      <Form form={form} layout="vertical" onFinish={submit} requiredMark={false}>
        <Row gutter={12}>
          <Col span={12}>
            <Form.Item name="firstName" label="First name" rules={[{ required: true, whitespace: true }, { max: 50 }]}>
              <Input autoComplete="given-name" />
            </Form.Item>
          </Col>
          <Col span={12}>
            <Form.Item name="lastName" label="Last name" rules={[{ required: true, whitespace: true }, { max: 50 }]}>
              <Input autoComplete="family-name" />
            </Form.Item>
          </Col>
        </Row>
        <Form.Item name="email" label="Email" rules={[{ required: true, type: 'email' }]}>
          <Input autoComplete="email" />
        </Form.Item>
        <Form.Item name="phoneNumber" label="Mobile number" rules={[{ required: true }, PHONE_RULE]}>
          <Input addonBefore="+91" maxLength={10} autoComplete="tel-national" />
        </Form.Item>
        <Form.Item name="password" label="Password" rules={[{ required: true }, PASSWORD_RULE]} hasFeedback>
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Form.Item
          name="confirm"
          label="Confirm password"
          dependencies={['password']}
          hasFeedback
          rules={[
            { required: true },
            ({ getFieldValue }) => ({
              validator: (_, value) =>
                !value || getFieldValue('password') === value
                  ? Promise.resolve()
                  : Promise.reject(new Error('Passwords do not match')),
            }),
          ]}
        >
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        {error && <Alert type="error" message={error} showIcon className="mb-4" />}
        <Button type="primary" htmlType="submit" block size="large" loading={loading}>
          Sign up
        </Button>
      </Form>
      <div className="mt-4 text-sm flex justify-between">
        <span>
          Already registered? <Link to="/login">Log in</Link>
        </span>
        {isMerchant ? <Link to="/signup">Sign up as a customer</Link> : <Link to="/partner">Own a restaurant?</Link>}
      </div>
    </AuthCard>
  );
};

export default Signup;
