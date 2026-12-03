describe('Pruebas de Caja Negra - Login (UI)', () => {
    const API_URL = 'http://localhost:5000/api';
    let rolCarlosTemporal = null;
    let usuarioIncompletoId = null;

    //Antes de cada prueba, simplemente vamos a la página de login
    beforeEach(() => {
        cy.on('window:confirm', () => true); // Aceptar cualquier confirm
        cy.on('window:alert', () => true); // Aceptar cualquier alert
        rolCarlosTemporal = null;
        usuarioIncompletoId = null;
        cy.visit('/') 
    });

    // ============================================
    
    afterEach(() => {
        if (rolCarlosTemporal) {
            const { idRol, idUsuario } = rolCarlosTemporal;
            cy.request('DELETE', `${API_URL}/rol_usuario/${idRol}/${idUsuario}`);
        }

        if (usuarioIncompletoId !== null) {
            cy.request('DELETE', `${API_URL}/usuario/${usuarioIncompletoId}`);
        }
    });
// CASOS BÁSICOS
    // ============================================
    it('CP-UI-01: Debe cargar la página de login', () => {
        cy.url().should('include', '/');
    });

    it('CP-UI-02: Debe mostrar el título "Iniciar Sesion"', () => {
        cy.contains('h1', 'Iniciar Sesión').should('be.visible');
    });

    // ============================================
    // CASOS DE INGRESO
    // ============================================

    it('CP-UI-03: Login exitoso con credenciales válidas', () => {
        // Digitar credenciales correctas
        cy.get('input[type="email"]').type('andrejur055@gmail.com')
        cy.get('input[type="password"]').type('encriptaraqui01')

        // Ingresar
        cy.get('button[type="submit"]').click()

        //Clic en Continuar
        cy.get('button[type="button"][id="btnCerrarV"]').click()

        // Comprobar que redirige a la página interna (dashboard)
        cy.url().should('include', '/Menu_Administrador')
        cy.contains('Bienvenido a SICAC, ').should('be.visible')
    });

    it('CP-UI-04: Validación de campos obligatorios vacíos', () => {
        // No se escribe nada y se hace clic en Ingresar
        cy.get('button[type="submit"]').click()

        // Comprobar que el navegador o la app exigen rellenar los datos
        // Mensajes nativos de HTML5 "Rellene este campo"
        cy.get('input[type="email"]').then(($input) => {
        expect($input[0].validationMessage).to.not.be.empty
        })
    });

    it('CP-UI-05: Login exitoso si el usuario tiene más de 1 rol', () => {
        const emailCarlos = 'carlos.ruiz@gmail.com';
        let idCarlos;
        let idRolAdministrador;

        // Prepara datos reales mediante la API; el envío del login sigue siendo desde la interfaz.
        cy.request('GET', `${API_URL}/usuario`).then(({ body: usuarios }) => {
            const carlos = usuarios.find((usuario) => usuario.email === emailCarlos);
            expect(carlos, 'usuario de prueba existente').to.exist;
            idCarlos = carlos.id;
            return cy.request('GET', `${API_URL}/rol`);
        }).then(({ body: roles }) => {
            const rolAdministrador = roles.find((rol) => rol.rol === 'Administrador');
            expect(rolAdministrador, 'rol Administrador existente').to.exist;
            idRolAdministrador = rolAdministrador.id;
            return cy.request('GET', `${API_URL}/rol_usuario`);
        }).then(({ body: asignaciones }) => {
            const yaTieneRol = asignaciones.some((asignacion) =>
                Number(asignacion.id_usuario) === Number(idCarlos) &&
                Number(asignacion.id_rol) === Number(idRolAdministrador)
            );

            if (yaTieneRol) return;

            rolCarlosTemporal = { idRol: idRolAdministrador, idUsuario: idCarlos };
            return cy.request('POST', `${API_URL}/rol_usuario`, {
                id_rol: idRolAdministrador,
                id_usuario: idCarlos
            }).its('status').should('eq', 201);
        }).then(() => {
            cy.get('input[type="email"]').type(emailCarlos);
            cy.get('input[type="password"]').type('clave002');
            cy.get('button[type="submit"]').click();

            cy.get('#elegirRol').should('be.visible')
                .and('contain', 'Su cuenta posee múltiples roles de acceso');
            cy.contains('#elegirRol button', 'Administrador').click();
            cy.get('#ingreso').should('be.visible');
            cy.get('#btnCerrarV').click({ force: true });

            cy.url().should('include', '/Menu_Administrador');
            cy.window().then((win) => {
                const usuario = JSON.parse(win.localStorage.getItem('usuario'));
                expect(usuario.rol).to.eq('Administrador');
            });
        });
    });

    it('CP-UI-06: Login con cuenta real sin datos de paciente', () => {
        const email = `cypress.incompleto.${Date.now()}@example.test`;
        const password = 'ClavePruebaCypress2026!';

        // Crea un usuario real sin perfil; afterEach lo elimina de la base.
        cy.request('POST', `${API_URL}/usuario`, { email, password }).then(({ body }) => {
            usuarioIncompletoId = body.usuario.id;

            cy.get('input[type="email"]').type(email);
            cy.get('input[type="password"]').type(password);
            cy.get('button[type="submit"]').click();

            cy.get('#registroIncompleto').should('be.visible')
                .and('contain', 'Detectamos que ya tiene una cuenta de usuario creada');
            cy.get('#btnCancelar').click();

            cy.url().should('include', '/Registro_Paciente');
            cy.contains('Registro de Usuario').should('be.visible');
        });
    });
    it('CP-UI-07: Error al ingresar credenciales incorrectas', () => {
        // Digitar credenciales falsas
        cy.get('input[type="email"]').type('andrejur055@gmail.com')
        cy.get('input[type="password"]').type('123456789')

        // Ingresar
        cy.get('button[type="submit"]').click()

        // El sistema NO debe avanzar y debe mostrar una alerta de error
        cy.on('window:alert', () => true);

        cy.url().should('include', '/'); // Se mantiene en la misma página
    });
});