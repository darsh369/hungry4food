import { Tag } from 'antd';
import { STATUS_COLORS, STATUS_LABELS } from 'utils/format';

const StatusTag = ({ status }) => <Tag color={STATUS_COLORS[status]}>{STATUS_LABELS[status] || status}</Tag>;

export default StatusTag;
