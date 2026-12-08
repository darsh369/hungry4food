import { Button } from 'antd';
import { MinusOutlined, PlusOutlined } from '@ant-design/icons';

const QuantityControl = ({ quantity, onChange, max = 10 }) => (
  <div className="inline-flex items-center gap-2 border border-solid border-gray-300 rounded-md px-1">
    <Button size="small" type="text" icon={<MinusOutlined />} onClick={() => onChange(-1)} aria-label="Remove one" />
    <span className="min-w-[1.5rem] text-center font-semibold" data-testid="qty">
      {quantity}
    </span>
    <Button
      size="small"
      type="text"
      icon={<PlusOutlined />}
      onClick={() => onChange(1)}
      disabled={quantity >= max}
      aria-label="Add one"
    />
  </div>
);

export default QuantityControl;
