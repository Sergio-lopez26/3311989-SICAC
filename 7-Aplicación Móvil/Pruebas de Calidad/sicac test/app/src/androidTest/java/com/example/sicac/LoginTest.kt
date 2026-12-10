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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.sicac.login.ActivityLogin
import org.junit.FixMethodOrder
import org.junit.runners.MethodSorters

@FixMethodOrder(MethodSorters.NAME_ASCENDING) //Esto para ejecutar en orden los test
@RunWith(AndroidJUnit4::class)
class LoginTest
{

    @get:Rule
    val activityRule = ActivityScenarioRule(ActivityLogin::class.java)

    @Test
    fun cp01_verificarCargaComponentesLogin() {
        //Verifica que el logo, los campos de texto y los botones sean visibles al abrir la app
        onView(withId(R.id.imgLogo)).check(matches(isDisplayed()))
        onView(withId(R.id.etEmail)).check(matches(isDisplayed()))
        onView(withId(R.id.etPassword)).check(matches(isDisplayed()))
        onView(withId(R.id.btnIngresar)).check(matches(isDisplayed()))
        onView(withId(R.id.btnRegistrarse)).check(matches(isDisplayed()))
    }

    @Test
    fun cp02_verificarEntradaDeDatosEnFormulario() {
        //Simula que el usuario escribe su correo y contraseña, y cierra el teclado
        onView(withId(R.id.etEmail))
            .perform(typeText("paciente.test@gmail.com"), closeSoftKeyboard())

        onView(withId(R.id.etPassword))
            .perform(typeText("123456789"), closeSoftKeyboard())

        //Verifica que el texto ingresado coincide en el campo de correo
        onView(withId(R.id.etEmail))
            .check(matches(withText("paciente.test@gmail.com")))
    }

    @Test
    fun cp03_verificarNavegacionARegistro() {
        //Simula el clic en el botón Registrarse para validar la transición de pantalla
        onView(withId(R.id.btnRegistrarse)).perform(click())
    }

    @Test
    fun cp04_verificarModalContrasenaCorta() {
        //Escribe correo válido pero contraseña menor a 8 caracteres
        onView(withId(R.id.etEmail))
            .perform(typeText("andrejur055@gmail.com"), closeSoftKeyboard())
        onView(withId(R.id.etPassword))
            .perform(typeText("1234567"), closeSoftKeyboard())

        onView(withId(R.id.btnIngresar)).perform(click())

        //Verifica que aparece el AlertDialog de precaución
        onView(withText("¡Precaución!")).check(matches(isDisplayed()))
        onView(withText("Aceptar")).perform(click())
    }

    @Test
    fun cp05_verificarLoginAdminYRedireccion() {
        //Se ingresan credenciales reales del Admin
        onView(withId(R.id.etEmail))
            .perform(typeText("andrejur055@gmail.com"), closeSoftKeyboard())
        onView(withId(R.id.etPassword))
            .perform(typeText("encriptaraqui01"), closeSoftKeyboard())

        onView(withId(R.id.btnIngresar)).perform(click())

        //Modal de éxito, pero de manera simple
        esperarTexto("¡Ingreso Exitoso!", segundosMax = 15)

        val toqueFisico = GeneralClickAction(Tap.SINGLE, GeneralLocation.CENTER, Press.FINGER, 0, 0)
        onView(withText("Continuar")).perform(toqueFisico)

        //Verifica que cargó el Menú de inicio en modo Admin (por así decirlo)
        Thread.sleep(1000) //Esto es para que se de un tiempo de espera previo
        onView(withId(R.id.toolbarAdmin)).check(matches(isDisplayed()))
    }

    //Ahora lo mismo de arriba, pero con los otros roles, para ahorrar tiempo
    @Test
    fun cp06_verificarLoginMedicoYRedireccion() {
        onView(withId(R.id.etEmail))
            .perform(typeText("carlos.ruiz@gmail.com"), closeSoftKeyboard())
        onView(withId(R.id.etPassword))
            .perform(typeText("clave002"), closeSoftKeyboard())

        onView(withId(R.id.btnIngresar)).perform(click())

        esperarTexto("¡Ingreso Exitoso!")
        onView(withText("Continuar")).perform(click())

        Thread.sleep(1000)
        onView(withId(R.id.toolbarMedico)).check(matches(isDisplayed()))
    }

    @Test
    fun cp07_verificarLoginPacienteYRedireccion() {
        onView(withId(R.id.etEmail))
            .perform(typeText("maria.lopez@gmail.com"), closeSoftKeyboard())
        onView(withId(R.id.etPassword))
            .perform(typeText("clave003"), closeSoftKeyboard())

        onView(withId(R.id.btnIngresar)).perform(click())

        esperarTexto("¡Ingreso Exitoso!")
        onView(withText("Continuar")).perform(click())

        Thread.sleep(1000)
        onView(withId(R.id.toolbarPaciente)).check(matches(isDisplayed()))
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
        // Si tras 10 segundos no aparece, lanza el error real de Espresso
        onView(withText(texto)).check(matches(isDisplayed()))
    }
}
