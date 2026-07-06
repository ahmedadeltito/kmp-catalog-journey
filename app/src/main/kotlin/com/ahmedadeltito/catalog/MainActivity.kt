package com.ahmedadeltito.catalog

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkResult
import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkUri
import com.ahmedadeltito.catalog.ui.nav.AppNavigation
import com.ahmedadeltito.catalog.ui.nav.Destinations
import com.ahmedadeltito.catalog.ui.theme.CatalogTheme

/**
 * The single activity.
 *
 * ### Week 5 additions
 *
 * On cold-start, `onCreate` looks at the launching [Intent] and hands its URI (if any) to
 * the deep-link dispatcher. The dispatcher — provided by `:deep-links-plugin`, populated
 * by every feature plugin's `@IntoMap<String, DeepLinkHandler>` — returns either a route
 * to start at, or [DeepLinkResult.Unhandled] which falls back to the list screen.
 *
 * `:app` doesn't know or care which routes exist. It just asks: "here's a URI — where
 * should I open?"
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val component = (application as CatalogApp).component

        val initialRoute = resolveInitialRoute(intent = intent, component = component)

        setContent {
            CatalogTheme {
                AppNavigation(component = component, initialRoute = initialRoute)
            }
        }
    }

    private fun resolveInitialRoute(
        intent: Intent?,
        component: com.ahmedadeltito.catalog.kernel.AppComponent
    ): String {
        val data: Uri = intent?.data ?: return Destinations.LIST
        val deepLinkUri = data.toDeepLinkUri() ?: return Destinations.LIST
        return when (val result = component.deepLinkDispatcher().dispatch(uri = deepLinkUri)) {
            is DeepLinkResult.Handled -> result.route
            DeepLinkResult.Unhandled -> Destinations.LIST
        }
    }

    private fun Uri.toDeepLinkUri(): DeepLinkUri? {
        val pathSegments = pathSegments.orEmpty()
        val path = pathSegments.firstOrNull() ?: host ?: return null
        val rest = if (pathSegments.isEmpty()) emptyList() else pathSegments.drop(1)
        val query = queryParameterNames.associateWith { name -> getQueryParameter(name).orEmpty() }
        return DeepLinkUri(path = path, segments = rest, query = query)
    }
}
