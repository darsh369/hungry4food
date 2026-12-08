import { Button, Upload } from 'antd';
import { UploadOutlined } from '@ant-design/icons';

const ACCEPT = 'image/jpeg,image/png,image/webp';

/** Picks one image file locally; it's uploaded together with the form. */
const ImagePicker = ({ file, onChange, onError }) => (
  <Upload
    accept={ACCEPT}
    maxCount={1}
    fileList={file ? [{ uid: '1', name: file.name, status: 'done' }] : []}
    beforeUpload={(f) => {
      if (!ACCEPT.split(',').includes(f.type)) {
        onError?.('Only JPEG, PNG or WEBP images');
      } else if (f.size > 5 * 1024 * 1024) {
        onError?.('Images must be 5 MB or smaller');
      } else {
        onChange(f);
      }
      return false; // don't upload on its own
    }}
    onRemove={() => onChange(null)}
  >
    <Button icon={<UploadOutlined />}>Choose image</Button>
  </Upload>
);

export default ImagePicker;
