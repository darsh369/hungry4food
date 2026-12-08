const inr = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 });

export const money = (value) => inr.format(Number(value || 0));

export const dateTime = (iso) =>
  iso
    ? new Date(iso).toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' })
    : '';

export const hours = (restaurant) => {
  if (!restaurant?.opensAt || !restaurant?.closesAt) return '';
  if (restaurant.opensAt === restaurant.closesAt) return 'Open 24 hours';
  return `${restaurant.opensAt} – ${restaurant.closesAt}`;
};

export const STATUS_LABELS = {
  PENDING_PAYMENT: 'Awaiting payment',
  PLACED: 'Placed',
  ACCEPTED: 'Accepted',
  PREPARING: 'Preparing',
  OUT_FOR_DELIVERY: 'Out for delivery',
  DELIVERED: 'Delivered',
  CANCELLED: 'Cancelled',
};

export const STATUS_COLORS = {
  PENDING_PAYMENT: 'gold',
  PLACED: 'blue',
  ACCEPTED: 'cyan',
  PREPARING: 'purple',
  OUT_FOR_DELIVERY: 'geekblue',
  DELIVERED: 'green',
  CANCELLED: 'default',
};

/** Button text for each move a restaurant can make. */
export const MERCHANT_ACTIONS = {
  ACCEPTED: 'Accept',
  PREPARING: 'Start preparing',
  OUT_FOR_DELIVERY: 'Send out',
  DELIVERED: 'Mark delivered',
  CANCELLED: 'Reject',
};

export const PAYMENT_LABELS = { CASH_ON_DELIVERY: 'Cash on delivery', UPI: 'UPI', CARD: 'Card' };

export const PASSWORD_RULE = {
  pattern: /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,64}$/,
  message: 'At least 8 characters with an uppercase letter, a lowercase letter and a number',
};

export const PHONE_RULE = { pattern: /^[6-9]\d{9}$/, message: 'Enter a valid 10-digit mobile number' };
