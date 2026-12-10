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
import org.hamcrest.Matchers.allOf

@FixMethodOrder(MethodSorters.NAME_ASCENDING)
@RunWith(AndroidJUnit4::class)

class GestionTiposDocTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(ActivityLogin::class.java)

    private val siglaPrueba = "RT"
    private val siglaActualizada = "RTE"

    private val nombreDocPrueba = "Tipo Doc Android Nuevo"

    @Test
    fun cp01_validarCampoVacioAlCrearTDoc() {

        loginYPaTDoc()

        //Abre el formulario de Nuevo Tipo de Documento y presiona Registrar sin nada escribir
        onView(withId(R.id.btnNuevo)).perform(click())
        Thread.sleep(500)
        onView(withId(R.id.btnRegistrar)).perform(scrollTo(), click())

        //Verifica que el formulario sigue visible sin registrar algo nuevo
        onView(withId(R.id.etSiglaNueva)).check(matches(isDisplayed()))
    }

    @Test
    fun cp02_crearTDoc() {

        loginYPaTDoc()

        //Abre el formulario Nuevo, escribe la sigla y el nombre, y registra
        onView(withId(R.id.btnNuevo)).perform(click())
        Thread.sleep(500)
        onView(withId(R.id.etSiglaNueva))
            .perform(scrollTo(), typeText(siglaPrueba), closeSoftKeyboard())
        onView(withId(R.id.etNombreDocumentoNuevo))
            .perform(scrollTo(), typeText(nombreDocPrueba), closeSoftKeyboard())
        onView(withId(R.id.btnRegistrar)).perform(scrollTo(), click())

        esperarTexto("¡Tipo de Documento Registrado!", segundosMax = 15)
        Thread.sleep(500)
        clicFisicoEnTexto("Continuar")
        Thread.sleep(1000)

        //Filtra en el buscador
        onView(withId(R.id.etBusquedaTDoc))
            .perform(scrollTo(), typeText(siglaPrueba), closeSoftKeyboard())
        Thread.sleep(500)
        onView(allOf(withId(R.id.tvSiglaTDoc), withText(siglaPrueba))).check(matches(isDisplayed()))
    }

    @Test
    fun cp03_actualizarTDoc() {

        loginYPaTDoc()

        onView(withId(R.id.etBusquedaTDoc))
            .perform(scrollTo(), typeText(siglaPrueba), closeSoftKeyboard())
        Thread.sleep(800)
        onView(allOf(withId(R.id.tvSiglaTDoc), withText(siglaPrueba))).perform(click())
        Thread.sleep(800)

        onView(withId(R.id.etSigla))
            .perform(scrollTo(), replaceText(siglaActualizada), closeSoftKeyboard())
        onView(withId(R.id.btnActualizar)).perform(scrollTo(), click())

        //Espera el modal y continua
        esperarTexto("¡Tipo de Documento Actualizado!", segundosMax = 15)
        Thread.sleep(500)
        clicFisicoEnTexto("Continuar")
        Thread.sleep(1000)

        //Verifica el cambio en el buscador
        onView(withId(R.id.etBusquedaTDoc))
            .perform(scrollTo(), replaceText(siglaActualizada), closeSoftKeyboard())
        Thread.sleep(500)
        onView(allOf(withId(R.id.tvSiglaTDoc), withText(siglaActualizada))).check(matches(isDisplayed()))
    }

    @Test
    fun cp04_eliminarTDoc() {

        loginYPaTDoc()

        onView(withId(R.id.etBusquedaTDoc))
            .perform(scrollTo(), typeText(siglaActualizada), closeSoftKeyboard())
        Thread.sleep(800)
        onView(allOf(withId(R.id.tvSiglaTDoc), withText(siglaActualizada))).perform(click())
        Thread.sleep(800)

        //Presiona Eliminar en el form de edición
        onView(withId(R.id.btnEliminar)).perform(scrollTo(), click())

        //Confirma el modal de elección
        esperarTexto("Eliminar Tipo de Documento", segundosMax = 10)
        Thread.sleep(500)
        clicFisicoEnTexto("Sí, eliminar")

        //Confirma el modal de confirmación (valga la redundancia XD)
        esperarTexto("¡Tipo de Documento Eliminado!", segundosMax = 15)
        Thread.sleep(500)
        clicFisicoEnTexto("Continuar")
        Thread.sleep(1000)
    }

    private fun loginYPaTDoc() {
        onView(withId(R.id.etEmail))
            .perform(typeText("andrejur055@gmail.com"), closeSoftKeyboard())
        onView(withId(R.id.etPassword))
            .perform(typeText("encriptaraqui01"), closeSoftKeyboard())
        onView(withId(R.id.btnIngresar)).perform(click())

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

        onView(withContentDescription(R.string.navigation_drawer_open)).perform(click())
        Thread.sleep(500)
        onView(withId(R.id.btnToggleUsuarios)).perform(click())
        onView(withId(R.id.btnGestionarTDocumento)).perform(click())
        Thread.sleep(2500)
    }

    private fun esperarTexto(texto: String, segundosMax: Int = 10) {
        val intentos = segundosMax * 2
        for (i in 1..intentos) {
            try {
                onView(withText(texto)).check(matches(isDisplayed()))
                return
            } catch (e: Exception) {
                Thread.sleep(500)
            }
        }
        onView(withText(texto)).check(matches(isDisplayed()))
    }

    private fun clicFisicoEnTexto(texto: String) {
        val toqueFisico = GeneralClickAction(Tap.SINGLE, GeneralLocation.CENTER, Press.FINGER, 0, 0)
        onView(withText(texto)).perform(toqueFisico)
    }
}