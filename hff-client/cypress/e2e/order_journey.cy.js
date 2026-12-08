describe('Customer orders, restaurant fulfils', () => {
  beforeEach(() => {
    cy.clearLocalStorage();
  });

  it('search -> add to cart -> pay -> merchant accepts -> customer sees it', () => {
    // Customer
    cy.loginAs('customer@hff.local');
    cy.visit('/');
    cy.get('[data-testid=search-input]').type('biryani');
    cy.get('[data-testid=search-button]').click();
    cy.contains('View full menu').first().click();

    cy.contains('[data-testid=menu-item]', 'Chicken Dum Biryani').within(() => {
      cy.get('[data-testid=add-button]').click();
    });
    cy.get('[data-testid=view-cart]').click();

    cy.get('[data-testid=cart-item]').should('have.length', 1);
    cy.get('[data-testid=address-input]').type('42 MG Road, Bengaluru');
    cy.get('[data-testid=place-order]').click();

    cy.url().should('match', /\/orders\/.+/);
    cy.get('[data-testid=pay-button]').click();
    cy.contains('Placed').should('be.visible');
    cy.url().then((url) => cy.wrap(url.split('/orders/')[1]).as('orderId'));
    cy.logout();

    // Restaurant (Biryani Bliss belongs to merchant1)
    cy.loginAs('merchant1@hff.local');
    cy.visit('/merchant/orders');
    cy.get('@orderId').then((orderId) => {
      cy.contains('[data-testid=merchant-order]', orderId.slice(0, 8)).within(() => {
        cy.contains('button', 'Accept').click();
      });
    });
    cy.logout();

    // Customer sees the new status
    cy.loginAs('customer@hff.local');
    cy.get('@orderId').then((orderId) => cy.visit(`/orders/${orderId}`));
    cy.contains('Accepted').should('be.visible');
  });

  it('protects merchant pages from customers', () => {
    cy.loginAs('customer@hff.local');
    cy.visit('/merchant/menu');
    cy.location('pathname').should('eq', '/');
  });
});
