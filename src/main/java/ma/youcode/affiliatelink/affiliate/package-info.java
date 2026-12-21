@ApplicationModule(allowedDependencies = {
        "profile", "profile::enums", "offre", "common::config", "common::exceptions",
        "common::events", "common::observability", "security"
})
package ma.youcode.affiliatelink.affiliate;

import org.springframework.modulith.ApplicationModule;