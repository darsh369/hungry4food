describe('Authentication', () => {
  it('shows a clear error for a wrong password', () => {
    cy.visit('/login');
    cy.get('[data-testid=email-input]').type('customer@hff.local');
    cy.get('[data-testid=password-input]').type('wrong-password');
    cy.get('[data-testid=login-button]').click();
    cy.get('[data-testid=login-error]').should('contain', 'Invalid email or password');
  });

  it('keeps the session across a page reload (HttpOnly refresh cookie)', () => {
    cy.loginAs('customer@hff.local');
    cy.reload();
    cy.get('[data-testid=user-menu]').should('be.visible');
    cy.window().then((win) => {
      // No tokens are stored where page scripts can read them.
      expect(JSON.stringify(win.localStorage)).not.to.match(/eyJ/);
      expect(win.document.cookie).not.to.contain('hff_rt');
    });
  });
});
