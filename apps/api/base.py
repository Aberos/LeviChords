"""Base view of the API, with token access and JSON errors."""

import json
from typing import Any, ClassVar, NoReturn, cast

from django.contrib.auth.decorators import login_not_required
from django.contrib.auth.models import User
from django.http import Http404, HttpRequest, HttpResponse, JsonResponse
from django.utils.decorators import method_decorator
from django.views import View
from django.views.decorators.cache import never_cache
from django.views.decorators.csrf import csrf_exempt

from apps.api.errors import ApiError
from apps.api.models import DeviceToken
from apps.api.services import TokenService

TOKEN_SCHEME = "bearer"


@method_decorator([csrf_exempt, login_not_required, never_cache], "dispatch")
class ApiView(View):
    """View that only accepts the token of a device, never cookies.

    Without cookies there is nothing for another site to reuse, which is
    why the CSRF check does not apply here.
    """

    public: ClassVar[bool] = False
    permissions: ClassVar[dict[str, str]] = {}

    access: DeviceToken
    user: User

    def dispatch(
        self, request: HttpRequest, *args: Any, **kwargs: Any
    ) -> HttpResponse:
        """Check the access before the view and turn errors into JSON."""
        try:
            if not self.public:
                self._authenticate(request)
                self._check_permission(request)
            response = super().dispatch(request, *args, **kwargs)
            return cast(HttpResponse, response)
        except ApiError as error:
            return error.response()
        except Http404:
            return ApiError(404, "Este item não existe mais.").response()

    def http_method_not_allowed(
        self, request: HttpRequest, *args: Any, **kwargs: Any
    ) -> NoReturn:
        """Answer unknown methods with JSON too."""
        raise ApiError(405, "Operação não disponível.")

    def _authenticate(self, request: HttpRequest) -> None:
        """Identify the user by the token of the device."""
        header = request.headers.get("Authorization", "")
        scheme, _, token = header.partition(" ")
        access = None
        if scheme.lower() == TOKEN_SCHEME and token.strip():
            access = TokenService.authenticate(token.strip())
        if access is None:
            raise ApiError(401, "Entre novamente para continuar.")
        self.access = access
        self.user = access.user
        request.user = access.user

    def _check_permission(self, request: HttpRequest) -> None:
        """Require the permission declared for the method."""
        name = self.permissions.get((request.method or "").lower())
        if name is not None and not self.user.has_perm(name):
            raise ApiError(403, "Seu nível de acesso não permite isso.")


def read_body(request: HttpRequest) -> dict[str, Any]:
    """Return the JSON object sent by the app."""
    try:
        body = json.loads(request.body)
    except ValueError as error:
        raise ApiError(400, "Os dados enviados são inválidos.") from error
    if not isinstance(body, dict):
        raise ApiError(400, "Os dados enviados são inválidos.")
    return body


def no_content() -> HttpResponse:
    """Return the answer of operations without data."""
    return HttpResponse(status=204)


def created(data: dict[str, Any]) -> JsonResponse:
    """Return the item that was just created."""
    return JsonResponse(data, status=201)
