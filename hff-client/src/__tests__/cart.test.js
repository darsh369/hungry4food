import cartReducer, { addToCart, changeQty, deliveryFeeFor, emptyCart, MAX_QTY } from 'store/cart';

const r1 = { id: 'r1', name: 'Biryani Bliss', address: { city: 'Bengaluru' } };
const r2 = { id: 'r2', name: 'Dosa Corner', address: { city: 'Bengaluru' } };
const biryani = { id: 'p1', name: 'Chicken Biryani', price: 289, veg: false };
const dosa = { id: 'p2', name: 'Masala Dosa', price: '99.00', veg: true };

describe('cart reducer', () => {
  it('adds items and increments quantity', () => {
    let state = cartReducer(emptyCart, addToCart(r1, biryani));
    state = cartReducer(state, addToCart(r1, biryani));
    expect(state.restaurant.id).toBe('r1');
    expect(state.items.p1.quantity).toBe(2);
  });

  it('keeps one restaurant per cart', () => {
    let state = cartReducer(emptyCart, addToCart(r1, biryani));
    state = cartReducer(state, addToCart(r2, dosa));
    expect(state.restaurant.id).toBe('r2');
    expect(Object.keys(state.items)).toEqual(['p2']);
    expect(state.items.p2.price).toBe(99);
  });

  it('caps quantity and removes items at zero', () => {
    let state = emptyCart;
    for (let i = 0; i < MAX_QTY + 3; i += 1) state = cartReducer(state, addToCart(r1, biryani));
    expect(state.items.p1.quantity).toBe(MAX_QTY);

    state = cartReducer(state, changeQty('p1', -MAX_QTY));
    expect(state).toEqual(emptyCart);
  });

  it('charges delivery below the free-delivery threshold only', () => {
    expect(deliveryFeeFor(200)).toBe(40);
    expect(deliveryFeeFor(499)).toBe(0);
  });
});
