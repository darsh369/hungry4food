import { Card } from 'antd';

const AuthCard = ({ title, subtitle, children }) => (
  <div className="flex justify-center py-6">
    <Card className="w-full max-w-md shadow-sm">
      <h1 className="text-2xl font-bold m-0" data-testid="auth-title">
        {title}
      </h1>
      {subtitle && <p className="text-gray-500 mt-1">{subtitle}</p>}
      <div className="mt-4">{children}</div>
    </Card>
  </div>
);

export default AuthCard;
