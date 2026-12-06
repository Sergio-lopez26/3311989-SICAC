package com.example.sicac

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.GeneralClickAction
import androidx.test.espresso.action.GeneralLocation
import androidx.test.espresso.action.Press
import androidx.test.espresso.action.Tap
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.sicac.login.ActivityLogin
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

@FixMethodOrder(MethodSorters.NAME_ASCENDING)
@RunWith(AndroidJUnit4::class)

class GestionVisualAdminTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(ActivityLogin::class.java)

    @Test
    fun cp01_navegarAGestionarPacientesYMedicos() {
        //Inicia sesión como Admin para obtener el Token JWT real
        iniciarSesionAdmin()

        //Abre el menú lateral con el botón hamburguesa
        onView(withContentDescription(R.string.navigation_drawer_open)).perform(click())
        Thread.sleep(500)

        //Abre el menu lateral y Despliega Pacientes
        onView(withId(R.id.btnTogglePacientes)).perform(click())
        onView(withId(R.id.btnGestionarPacientes)).perform(click())
        Thread.sleep(2500)

        //Abre el menú lateral y Despliega Médicos
        onView(withContentDescription(R.string.navigation_drawer_open)).perform(click())
        Thread.sleep(500)
        onView(withId(R.id.btnToggleMedicos)).perform(click())
        onView(withId(R.id.btnGestionarMedicos)).perform(click())
        Thread.sleep(2500)
    }

    @Test
    fun cp02_navegarAGestionarRolesYTDocumentos() {

        iniciarSesionAdmin()

        //Abre el menú lateral y despliega Roles
        onView(withContentDescription(R.string.navigation_drawer_open)).perform(click())
        Thread.sleep(500)
        onView(withId(R.id.btnToggleUsuarios)).perform(click())
        onView(withId(R.id.btnGestionarRoles)).perform(click())
        Thread.sleep(2500)

        //Abre el menú lateral y despliega Tipos de Documento
        onView(withContentDescription(R.string.navigation_drawer_open)).perform(click())
        Thread.sleep(500)
        //onView(withId(R.id.btnToggleUsuarios)).perform(click()) -> Este ya no, porque queda desplegado "internamente"
        onView(withId(R.id.btnGestionarTDocumento)).perform(click())
        Thread.sleep(2500)

        //Abre el menú lateral y despliega Rol de Usuario
        onView(withContentDescription(R.string.navigation_drawer_open)).perform(click())
        Thread.sleep(500)
        onView(withId(R.id.btnGestionarRolUsuario)).perform(click())
        Thread.sleep(2500)
    }

    @Test
    fun cp03_verificarCerrarSesionAdmin() {

        iniciarSesionAdmin()
        //Presiona Cerrar Sesión
        onView(withId(R.id.btnCerrarSesion)).perform(click())
        Thread.sleep(500)

        //Verifica el modal y usa el toque físico en "Salir"
        onView(withText("Cerrar Sesión")).check(matches(isDisplayed()))
        Thread.sleep(500)
        val toqueFisico = GeneralClickAction(Tap.SINGLE, GeneralLocation.CENTER, Press.FINGER, 0, 0)
        onView(withText("Salir")).perform(toqueFisico)

        //Verifica que regresó a la pantalla de Login
        Thread.sleep(1000)
        onView(withId(R.id.btnIngresar)).check(matches(isDisplayed()))
    }

    private fun iniciarSesionAdmin() {
        onView(withId(R.id.etEmail))
            .perform(typeText("andrejur055@gmail.com"), closeSoftKeyboard())
        onView(withId(R.id.etPassword))
            .perform(typeText("encriptaraqui01"), closeSoftKeyboard())
        onView(withId(R.id.btnIngresar)).perform(click())

        // Espera el modal de éxito (hasta 15s)
        for (i in 1..30) {
            try {
                onView(withText("¡Ingreso Exitoso!")).check(matches(isDisplayed()))
                break
            } catch (e: Exception) {
                Thread.sleep(500)
            }
        }
        Thread.sleep(800)
        val toqueFisico = GeneralClickAction(Tap.SINGLE, GeneralLocation.CENTER, Press.FINGER, 0, 0)
        onView(withText("Continuar")).perform(toqueFisico)
        Thread.sleep(1000)
    }
}