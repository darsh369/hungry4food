import { errorMessage, fieldErrors } from 'api/client';

describe('errorMessage', () => {
  it('uses the server message', () => {
    expect(errorMessage({ response: { data: { message: 'Invalid email or password' } } })).toBe(
      'Invalid email or password',
    );
  });

  it('joins field errors', () => {
    const e = { response: { data: { errors: { email: 'must be valid', password: 'too short' } } } };
    expect(errorMessage(e)).toBe('email: must be valid · password: too short');
    expect(fieldErrors(e)).toEqual({ email: 'must be valid', password: 'too short' });
  });

  it('explains network failures', () => {
    expect(errorMessage({})).toMatch(/Cannot reach the server/);
  });
});
