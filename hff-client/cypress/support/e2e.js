// Demo accounts are created by the services when SEED_DEMO_DATA=true (the docker-compose default).
const PASSWORD = Cypress.env('DEMO_PASSWORD') || 'Demo@12345';

Cypress.Commands.add('loginAs', (email) => {
  cy.visit('/login');
  cy.get('[data-testid=email-input]').type(email);
  cy.get('[data-testid=password-input]').type(PASSWORD);
  cy.get('[data-testid=login-button]').click();
  cy.get('[data-testid=user-menu]').should('be.visible');
});

Cypress.Commands.add('logout', () => {
  cy.get('[data-testid=user-menu]').click();
  cy.contains('Log out').click();
  cy.contains('Log in').should('be.visible');
});
