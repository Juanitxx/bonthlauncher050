# Pagos con PayPal (Bonth Coins y Bonth+)

El servidor cobra con PayPal y da lo comprado solo cuando PayPal confirma el pago.
Los precios y lo que da cada paquete salen de `server/store.json` (`packs` y `plus`), nunca del navegador.

Mientras no pongas las claves de PayPal en Render, todo sigue en **modo de prueba** (no cobra nada).

## 1. Cuenta de PayPal
Necesitas una cuenta **PayPal Business** (es gratis). Para abrirla, PayPal pide ser **mayor de edad**;
si no lo eres, la cuenta tiene que estar a nombre de tu papá, tu mamá o un adulto responsable.

## 2. Crear la app en PayPal
1. Entra a https://developer.paypal.com con esa cuenta.
2. Ve a **Apps & Credentials**.
3. Arriba elige **Sandbox** (para probar primero).
4. Dale a **Create App**, ponle de nombre `Bonth Client` y créala.
5. Ahí ves el **Client ID** y el **Secret**. No los compartas con nadie.

## 3. Ponerlas en Render
En Render abre `bonth-server`, ve a **Environment** y agrega:
- `PAYPAL_CLIENT_ID` = el Client ID.
- `PAYPAL_SECRET` = el Secret.
- `PAYPAL_MODE` = `sandbox` (para probar).

Guarda. Render reinicia el servidor y los botones de compra ya abren PayPal.

## 4. Probar con dinero de mentira
En developer.paypal.com, en **Testing Tools → Sandbox Accounts**, hay una cuenta **Personal** de prueba.
Compra un paquete en bonthclient.site y paga con esa cuenta. Al volver a la web te llegan las monedas.
En tu Gist, `balances.json` muestra las monedas compradas en `compradas`, y `state.json` guarda cada orden en `orders`.

## 5. Cobrar de verdad
1. En developer.paypal.com cambia de **Sandbox** a **Live** y crea la app otra vez.
2. En Render cambia `PAYPAL_CLIENT_ID` y `PAYPAL_SECRET` por los de **Live**.
3. Cambia `PAYPAL_MODE` a `live`.

## Bonth+
Se vende como **1 mes** por pago (no es una suscripción que se renueva sola).
Si alguien compra otra vez, se le suma otro mes.
Para activarlo, en `store.json` pon `"plus": { ..., "available": true }` y súbelo.
Lo que des a mano en `admin.json → plus` sigue funcionando igual y se suma a lo comprado.

## Reembolsos
Si devuelves un pago desde PayPal, quítale las monedas a mano: en `admin.json → coins`, resta lo que compró
(el número puede quedar negativo; por ejemplo, `"Pepe": -500`).
