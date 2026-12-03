describe('Pruebas de Caja Negra - Perfil Paciente (UI)', () => {

const guardarNumeroCelular = (numero) => {
    cy.get('#numero_celular').clear().type(String(numero));
    cy.get('#btnActualizar').click();
    cy.get('#actualiza').should('be.visible');
    cy.get('#btnCerrarV').click();
    cy.get('#numero_celular').should('have.value', String(numero));
};

    // Registrar el handler del confirm UNA VEZ, antes de todos los tests
    beforeEach(() => {
        cy.on('window:confirm', () => true); // Aceptar cualquier confirm
        cy.on('window:alert', () => true); // Aceptar cualquier alert
        cy.visit('/');

        cy.get('input[type="email"]').type('laura.martinez@gmail.com');
        cy.get('input[type="password"]').type('clave001');
        cy.get('button[type="submit"]').click();

        cy.get('#elegirRol.show, #ingreso.show').should('exist').then(($modal) => {
            if ($modal.attr('id') === 'elegirRol') {
                cy.contains('#elegirRol button[type="button"]', 'Paciente').click();
            }
        });

        cy.get('#ingreso').should('be.visible');
        cy.window().then((win) => {
            const usuario = JSON.parse(win.localStorage.getItem('usuario'));
            expect(usuario?.rol).to.eq('Paciente');
        });
        cy.get('#btnCerrarV').should('be.visible').click({ force: true });
        cy.url().should('include', '/Menu_Paciente');
        cy.visit('/Perfil_Paciente');
    });

    // ============================================
    // CASOS BÁSICOS
    // ============================================
    it('CP-UI-01: Debe cargar la página de perfil del paciente', () => {
        cy.url().should('include', '/Perfil_Paciente');
    });

    it('CP-UI-02: Debe mostrar el título "Mi Perfil"', () => {
        cy.contains('h1', 'Mi Perfil').should('be.visible');
    });

    // ============================================
    // CASO DE ACTUALIZACIÓN
    // ============================================
    it('CP-UI-03: Debe abrir la edicion del perfil y actualizar un campo', () => {
        cy.get('#numero_celular').invoke('val').should('not.be.empty').then((numeroInicial) => {
            const numeroTemporal = String(numeroInicial) === '3102546798' ? '3102546799' : '3102546798';
            guardarNumeroCelular(numeroTemporal);
            guardarNumeroCelular(numeroInicial);
        });
    });


    it('CP-UI-04: Debe actualizar el numero de celular y restaurar su valor inicial', () => {
        cy.get('#numero_celular').invoke('val').should('not.be.empty').then((numeroInicial) => {
            const numeroTemporal = String(numeroInicial) === '3114567890' ? '3114567891' : '3114567890';
            guardarNumeroCelular(numeroTemporal);
            guardarNumeroCelular(numeroInicial);
        });
    });

});

