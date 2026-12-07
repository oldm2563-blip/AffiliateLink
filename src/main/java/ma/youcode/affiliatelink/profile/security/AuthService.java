
package ma.youcode.affiliatelink.profile.security;

import ma.youcode.affiliatelink.profile.dto.request.LoginFormDTO;
import ma.youcode.affiliatelink.profile.dto.request.RefreshTokenRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AuthResponseDTO;

public interface AuthService {

    AuthResponseDTO login(LoginFormDTO dto);

    AuthResponseDTO refresh(RefreshTokenRequestDTO dto);
}
