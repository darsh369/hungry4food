/**
 * The cart holds items from one restaurant at a time (like Swiggy/Zomato).
 * Prices here are for display only - the order service recalculates everything.
 */
const ADD = 'cart/add';
const CHANGE_QTY = 'cart/changeQty';
const CLEAR = 'cart/clear';

export const MAX_QTY = 10;

export const emptyCart = { restaurant: null, items: {} };

export default function cartReducer(state = emptyCart, action) {
  switch (action.type) {
    case ADD: {
      const { restaurant, product } = action;
      const sameRestaurant = state.restaurant && state.restaurant.id === restaurant.id;
      const items = sameRestaurant ? state.items : {};
      const current = items[product.id]?.quantity || 0;
      if (current >= MAX_QTY) return state;
      return {
        restaurant: { id: restaurant.id, name: restaurant.name, city: restaurant.address?.city },
        items: {
          ...items,
          [product.id]: {
            productId: product.id,
            name: product.name,
            price: Number(product.price),
            veg: product.veg,
            quantity: current + 1,
          },
        },
      };
    }
    case CHANGE_QTY: {
      const item = state.items[action.productId];
      if (!item) return state;
      const quantity = Math.min(item.quantity + action.delta, MAX_QTY);
      const items = { ...state.items };
      if (quantity <= 0) {
        delete items[action.productId];
      } else {
        items[action.productId] = { ...item, quantity };
      }
      return Object.keys(items).length === 0 ? emptyCart : { ...state, items };
    }
    case CLEAR:
      return emptyCart;
    default:
      return state;
  }
}

export const addToCart = (restaurant, product) => ({ type: ADD, restaurant, product });
export const changeQty = (productId, delta) => ({ type: CHANGE_QTY, productId, delta });
export const clearCart = () => ({ type: CLEAR });

export const selectCart = (state) => state.cart;
export const selectCartCount = (state) =>
  Object.values(state.cart.items).reduce((sum, i) => sum + i.quantity, 0);
export const selectCartTotal = (state) =>
  Object.values(state.cart.items).reduce((sum, i) => sum + i.price * i.quantity, 0);

// Same rule as the order service (app.delivery in hff-order-service), shown before checkout.
export const DELIVERY_FEE = 40;
export const FREE_DELIVERY_ABOVE = 499;
export const deliveryFeeFor = (itemsTotal) => (itemsTotal >= FREE_DELIVERY_ABOVE ? 0 : DELIVERY_FEE);
