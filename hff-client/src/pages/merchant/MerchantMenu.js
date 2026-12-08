import { useCallback, useEffect, useState } from 'react';
import { Alert, App, Button, Empty, Form, Input, InputNumber, Modal, Popconfirm, Skeleton, Switch, Table } from 'antd';
import { PlusOutlined } from '@ant-design/icons';
import { Link } from 'react-router-dom';
import FoodImage from 'components/FoodImage';
import ImagePicker from 'components/ImagePicker';
import VegMark from 'components/VegMark';
import { createProduct, deleteProduct, getMyProducts, updateProduct } from 'api/merchant';
import { errorMessage } from 'api/client';
import applyFieldErrors from 'utils/applyFieldErrors';
import { money } from 'utils/format';

const toRequest = (p) => ({
  name: p.name,
  description: p.description || '',
  price: p.price,
  veg: Boolean(p.veg),
  category: p.category,
  available: p.available !== false,
});

const MerchantMenu = () => {
  const { message } = App.useApp();
  const [form] = Form.useForm();
  const [products, setProducts] = useState(null);
  const [noRestaurant, setNoRestaurant] = useState(false);
  const [error, setError] = useState(null);
  const [editing, setEditing] = useState(null); // null = closed, {} = new, product = edit
  const [image, setImage] = useState(null);
  const [saving, setSaving] = useState(false);

  const load = useCallback(() => {
    getMyProducts()
      .then(setProducts)
      .catch((e) => {
        if (e.response?.data?.code === 'NO_RESTAURANT') setNoRestaurant(true);
        else setError(errorMessage(e));
      });
  }, []);

  useEffect(load, [load]);

  const open = (product) => {
    setEditing(product || {});
    setImage(null);
    form.resetFields();
    form.setFieldsValue(product ? toRequest(product) : { veg: true, available: true });
  };

  const save = async () => {
    const values = await form.validateFields();
    setSaving(true);
    try {
      if (editing.id) await updateProduct(editing.id, toRequest(values), image);
      else await createProduct(toRequest(values), image);
      message.success(editing.id ? 'Dish updated' : 'Dish added');
      setEditing(null);
      load();
    } catch (e) {
      if (!applyFieldErrors(form, e)) message.error(errorMessage(e));
    } finally {
      setSaving(false);
    }
  };

  const toggleAvailable = async (p, available) => {
    try {
      await updateProduct(p.id, { ...toRequest(p), available });
      load();
    } catch (e) {
      message.error(errorMessage(e));
    }
  };

  const remove = async (p) => {
    try {
      await deleteProduct(p.id);
      message.success('Dish removed');
      load();
    } catch (e) {
      message.error(errorMessage(e));
    }
  };

  if (noRestaurant) {
    return (
      <Empty description="Register your restaurant before adding a menu">
        <Link to="/merchant/restaurant">
          <Button type="primary">Register restaurant</Button>
        </Link>
      </Empty>
    );
  }
  if (error) return <Alert type="error" message={error} showIcon />;
  if (!products) return <Skeleton active />;

  const columns = [
    {
      title: 'Dish',
      key: 'name',
      render: (_, p) => (
        <div className="flex items-center gap-3">
          <FoodImage src={p.imageUrl} alt={p.name} className="w-12 h-12 rounded text-xs" />
          <div>
            <div className="flex items-center gap-2 font-medium">
              <VegMark veg={p.veg} /> {p.name}
            </div>
            <div className="text-xs text-gray-500">{p.description}</div>
          </div>
        </div>
      ),
    },
    { title: 'Category', dataIndex: 'category', responsive: ['md'] },
    { title: 'Price', dataIndex: 'price', render: money },
    {
      title: 'In stock',
      key: 'available',
      render: (_, p) => <Switch checked={p.available} onChange={(v) => toggleAvailable(p, v)} />,
    },
    {
      title: '',
      key: 'actions',
      render: (_, p) => (
        <span className="flex gap-2">
          <Button size="small" onClick={() => open(p)}>
            Edit
          </Button>
          <Popconfirm title="Remove this dish?" onConfirm={() => remove(p)} okText="Remove" okButtonProps={{ danger: true }}>
            <Button size="small" danger>
              Delete
            </Button>
          </Popconfirm>
        </span>
      ),
    },
  ];

  return (
    <div>
      <div className="flex items-center justify-between mb-4">
        <h1 className="text-2xl font-bold m-0">Menu</h1>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => open(null)} data-testid="add-dish">
          Add dish
        </Button>
      </div>
      <Table rowKey="id" columns={columns} dataSource={products} pagination={{ pageSize: 20 }} locale={{ emptyText: 'No dishes yet' }} />

      <Modal
        title={editing?.id ? 'Edit dish' : 'Add dish'}
        open={editing !== null}
        onOk={save}
        okText="Save"
        confirmLoading={saving}
        onCancel={() => setEditing(null)}
        destroyOnClose
      >
        <Form form={form} layout="vertical" requiredMark={false}>
          <Form.Item name="name" label="Name" rules={[{ required: true, whitespace: true }, { max: 80 }]}>
            <Input />
          </Form.Item>
          <Form.Item name="description" label="Description" rules={[{ max: 300 }]}>
            <Input.TextArea rows={2} />
          </Form.Item>
          <div className="flex gap-4">
            <Form.Item name="price" label="Price (₹)" rules={[{ required: true }]} className="flex-1">
              <InputNumber min={1} max={100000} precision={2} className="w-full" />
            </Form.Item>
            <Form.Item name="category" label="Category" rules={[{ required: true, whitespace: true }, { max: 40 }]} className="flex-1">
              <Input placeholder="e.g. Starters" />
            </Form.Item>
          </div>
          <div className="flex gap-8">
            <Form.Item name="veg" label="Vegetarian" valuePropName="checked">
              <Switch />
            </Form.Item>
            <Form.Item name="available" label="In stock" valuePropName="checked">
              <Switch />
            </Form.Item>
          </div>
          <Form.Item label="Photo">
            <ImagePicker file={image} onChange={setImage} onError={(m) => message.error(m)} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
};

export default MerchantMenu;
