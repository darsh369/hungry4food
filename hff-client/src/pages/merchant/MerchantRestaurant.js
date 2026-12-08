import { useEffect, useState } from 'react';
import { Alert, App, Button, Card, Col, Form, Input, Row, Skeleton, TimePicker } from 'antd';
import dayjs from 'dayjs';
import { useNavigate } from 'react-router-dom';
import FoodImage from 'components/FoodImage';
import ImagePicker from 'components/ImagePicker';
import { createRestaurant, getMyRestaurant, updateRestaurant } from 'api/merchant';
import { errorMessage } from 'api/client';
import applyFieldErrors from 'utils/applyFieldErrors';
import { PHONE_RULE } from 'utils/format';

const GST_RULE = {
  pattern: /^\d{2}[A-Z]{5}\d{4}[A-Z][1-9A-Z]Z[0-9A-Z]$/,
  message: 'Enter a valid 15-character GSTIN, e.g. 29ABCDE1234F1Z5',
};

const MerchantRestaurant = () => {
  const [form] = Form.useForm();
  const navigate = useNavigate();
  const { message } = App.useApp();
  const [restaurant, setRestaurant] = useState(undefined); // undefined = loading, null = none yet
  const [image, setImage] = useState(null);
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    getMyRestaurant()
      .then((r) => {
        setRestaurant(r);
        form.setFieldsValue({
          ...r,
          opensAt: dayjs(r.opensAt, 'HH:mm'),
          closesAt: dayjs(r.closesAt, 'HH:mm'),
        });
      })
      .catch((e) => {
        if (e.response?.status === 404) setRestaurant(null);
        else setError(errorMessage(e));
      });
  }, [form]);

  const submit = async (values) => {
    setSaving(true);
    setError(null);
    const data = {
      ...values,
      gstNo: values.gstNo.toUpperCase(),
      opensAt: values.opensAt.format('HH:mm'),
      closesAt: values.closesAt.format('HH:mm'),
    };
    try {
      if (restaurant) {
        setRestaurant(await updateRestaurant(data, image));
        message.success('Restaurant updated');
      } else {
        await createRestaurant(data, image);
        message.success('Restaurant created. Now add your menu.');
        navigate('/merchant/menu');
      }
      setImage(null);
    } catch (e) {
      if (!applyFieldErrors(form, e)) setError(errorMessage(e));
    } finally {
      setSaving(false);
    }
  };

  if (restaurant === undefined && !error) return <Skeleton active />;

  return (
    <div className="max-w-3xl mx-auto">
      <h1 className="text-2xl font-bold">{restaurant ? 'Restaurant profile' : 'Register your restaurant'}</h1>
      {!restaurant && (
        <Alert className="mb-4" type="info" showIcon message="Tell customers about your restaurant. You can change this later." />
      )}
      <Card>
        <Form form={form} layout="vertical" onFinish={submit} requiredMark={false}>
          <Row gutter={16}>
            <Col xs={24} md={12}>
              <Form.Item name="name" label="Restaurant name" rules={[{ required: true, whitespace: true }, { max: 80 }]}>
                <Input />
              </Form.Item>
            </Col>
            <Col xs={24} md={12}>
              <Form.Item name="category" label="Cuisine / category" rules={[{ required: true, whitespace: true }, { max: 40 }]}>
                <Input placeholder="e.g. North Indian, Pizza" />
              </Form.Item>
            </Col>
          </Row>
          <Form.Item name="description" label="Description" rules={[{ required: true, whitespace: true }, { max: 500 }]}>
            <Input.TextArea rows={3} showCount maxLength={500} />
          </Form.Item>
          <Row gutter={16}>
            <Col xs={24} md={8}>
              <Form.Item name="email" label="Contact email" rules={[{ required: true, type: 'email' }]}>
                <Input />
              </Form.Item>
            </Col>
            <Col xs={24} md={8}>
              <Form.Item name="phoneNumber" label="Phone" rules={[{ required: true }, PHONE_RULE]}>
                <Input maxLength={10} />
              </Form.Item>
            </Col>
            <Col xs={24} md={8}>
              <Form.Item name="gstNo" label="GSTIN" rules={[{ required: true }, GST_RULE]} normalize={(v) => v?.toUpperCase()}>
                <Input maxLength={15} />
              </Form.Item>
            </Col>
          </Row>
          <Form.Item name={['address', 'street']} label="Street address" rules={[{ required: true, whitespace: true }]}>
            <Input />
          </Form.Item>
          <Row gutter={16}>
            <Col xs={24} md={8}>
              <Form.Item name={['address', 'city']} label="City" rules={[{ required: true, whitespace: true }]}>
                <Input />
              </Form.Item>
            </Col>
            <Col xs={24} md={8}>
              <Form.Item name={['address', 'state']} label="State" rules={[{ required: true, whitespace: true }]}>
                <Input />
              </Form.Item>
            </Col>
            <Col xs={24} md={8}>
              <Form.Item
                name={['address', 'pinCode']}
                label="PIN code"
                rules={[{ required: true, pattern: /^\d{6}$/, message: 'Enter a 6-digit PIN code' }]}
              >
                <Input maxLength={6} />
              </Form.Item>
            </Col>
          </Row>
          <Row gutter={16}>
            <Col xs={12} md={8}>
              <Form.Item name="opensAt" label="Opens at" rules={[{ required: true }]}>
                <TimePicker format="HH:mm" minuteStep={15} className="w-full" />
              </Form.Item>
            </Col>
            <Col xs={12} md={8}>
              <Form.Item
                name="closesAt"
                label="Closes at"
                rules={[{ required: true }]}
                extra="Same as opening time = open 24 hours"
              >
                <TimePicker format="HH:mm" minuteStep={15} className="w-full" />
              </Form.Item>
            </Col>
          </Row>
          <Form.Item label="Photo">
            <div className="flex items-center gap-4">
              {restaurant?.imageUrl && (
                <FoodImage src={restaurant.imageUrl} alt={restaurant.name} className="w-24 h-16 rounded" />
              )}
              <ImagePicker file={image} onChange={setImage} onError={(m) => message.error(m)} />
            </div>
          </Form.Item>
          {error && <Alert type="error" message={error} showIcon className="mb-4" />}
          <Button type="primary" htmlType="submit" size="large" loading={saving}>
            {restaurant ? 'Save changes' : 'Create restaurant'}
          </Button>
        </Form>
      </Card>
    </div>
  );
};

export default MerchantRestaurant;
