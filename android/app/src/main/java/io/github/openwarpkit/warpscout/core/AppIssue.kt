package io.github.openwarpkit.warpscout.core

import androidx.annotation.StringRes
import io.github.openwarpkit.warpscout.R
import java.util.Locale
import kotlinx.coroutines.CancellationException

enum class AppIssue(@StringRes val title: Int, @StringRes val hint: Int) {
    MASQUE_NO_DATA(R.string.issue_masque_no_data, R.string.issue_masque_no_data_hint),
    INCLUDE_FILTER(R.string.issue_include_filter, R.string.issue_include_filter_hint),
    EXCLUDE_FILTER(R.string.issue_exclude_filter, R.string.issue_exclude_filter_hint),
    AWG_NO_DATA(R.string.issue_awg_no_data, R.string.issue_awg_no_data_hint),
    WG_NO_DATA(R.string.issue_wg_no_data, R.string.issue_wg_no_data_hint),
    NO_WORKING_ADDRESS(R.string.issue_no_working_address, R.string.issue_no_working_address_hint),
    NO_REACHABLE_PORTS(R.string.issue_no_reachable_ports, R.string.issue_no_reachable_ports_hint),
    I1_EXHAUSTED(R.string.issue_i1_exhausted, R.string.issue_i1_exhausted_hint),
    SCAN_FAILED(R.string.issue_scan_failed, R.string.issue_scan_failed_hint),
    NO_IPV6(R.string.issue_no_ipv6, R.string.issue_no_ipv6_hint),
    NO_IPV4(R.string.issue_no_ipv4, R.string.issue_no_ipv4_hint),
    NETWORK_UNAVAILABLE(R.string.issue_network_unavailable, R.string.issue_network_unavailable_hint),
    SCAN_SETUP_FAILED(R.string.issue_scan_setup_failed, R.string.issue_scan_setup_failed_hint),
    NETWORK_LOST(R.string.issue_network_lost, R.string.issue_network_lost_hint),
    OPERATION_ACTIVE(R.string.issue_operation_active, R.string.issue_operation_active_hint),
    ACCOUNT_REQUIRED(R.string.issue_account_required, R.string.issue_account_required_hint),
    INVALID_ACCOUNT(R.string.issue_invalid_account, R.string.issue_invalid_account_hint),
    MASQUE_ACCOUNT_MISSING(R.string.issue_masque_account_missing, R.string.issue_masque_account_missing_hint),
    OUTER_CREDENTIALS(R.string.issue_outer_credentials, R.string.issue_outer_credentials_hint),
    OUTER_IP_MISSING(R.string.issue_outer_ip_missing, R.string.issue_outer_ip_missing_hint),
    DUPLICATE_ACCOUNT(R.string.issue_duplicate_account, R.string.issue_duplicate_account_hint),
    INVALID_RELAY(R.string.issue_invalid_relay, R.string.issue_invalid_relay_hint),
    INVALID_PROXY(R.string.issue_invalid_proxy, R.string.issue_invalid_proxy_hint),
    REGISTRATION_RATE_LIMITED(R.string.issue_registration_rate_limited, R.string.issue_registration_rate_limited_hint),
    REGISTRATION_DNS(R.string.issue_registration_dns, R.string.issue_registration_dns_hint),
    REGISTRATION_UNREACHABLE(R.string.issue_registration_unreachable, R.string.issue_registration_unreachable_hint),
    REGISTRATION_RESPONSE(R.string.issue_registration_response, R.string.issue_registration_response_hint),
    REGISTRATION_FAILED(R.string.issue_registration_failed, R.string.issue_registration_failed_hint),
    ACCOUNT_ENCODING_FAILED(R.string.issue_account_encoding_failed, R.string.issue_account_encoding_failed_hint),
    INVALID_TARGET(R.string.issue_invalid_target, R.string.issue_invalid_target_hint),
    MIXED_IP_VERSIONS(R.string.issue_mixed_ip_versions, R.string.issue_mixed_ip_versions_hint),
    SUBNET_TOO_LARGE(R.string.issue_subnet_too_large, R.string.issue_subnet_too_large_hint),
    INVALID_PROTOCOL(R.string.issue_invalid_protocol, R.string.issue_invalid_protocol_hint),
    INVALID_TUNNEL_PING_COUNT(R.string.issue_invalid_tunnel_ping_count, R.string.issue_invalid_tunnel_ping_count_hint),
    PING_TARGET_REQUIRES_TUNNEL_PING(R.string.issue_ping_target_requires_tunnel_ping, R.string.issue_ping_target_requires_tunnel_ping_hint),
    INVALID_PING_TARGET(R.string.issue_invalid_ping_target, R.string.issue_invalid_ping_target_hint),
    INVALID_BEST_BY(R.string.issue_invalid_best_by, R.string.issue_invalid_best_by_hint),
    INVALID_PORT(R.string.issue_invalid_port, R.string.issue_invalid_port_hint),
    INVALID_MTU(R.string.issue_invalid_mtu, R.string.issue_invalid_mtu_hint),
    INVALID_SWEEP_PORTS(R.string.issue_invalid_sweep_ports, R.string.issue_invalid_sweep_ports_hint),
    CONFLICTING_PORT_OPTIONS(R.string.issue_conflicting_port_options, R.string.issue_conflicting_port_options_hint),
    UNSUPPORTED_SWEEP_PORTS(R.string.issue_unsupported_sweep_ports, R.string.issue_unsupported_sweep_ports_hint),
    UNSUPPORTED_FILTER(R.string.issue_unsupported_filter, R.string.issue_unsupported_filter_hint),
    INVALID_JUNK_PARAMETERS(R.string.issue_invalid_junk_parameters, R.string.issue_invalid_junk_parameters_hint),
    INVALID_I1(R.string.issue_invalid_i1, R.string.issue_invalid_i1_hint),
    GENERATE_I1_FAILED(R.string.issue_generate_i1_failed, R.string.issue_generate_i1_failed_hint),
    SNI_PROTOCOL(R.string.issue_sni_protocol, R.string.issue_sni_protocol_hint),
    SNI_NOT_FOUND(R.string.issue_sni_not_found, R.string.issue_sni_not_found_hint),
    INVALID_OUTER_PROTOCOL(R.string.issue_invalid_outer_protocol, R.string.issue_invalid_outer_protocol_hint),
    INVALID_INNER_PROTOCOL(R.string.issue_invalid_inner_protocol, R.string.issue_invalid_inner_protocol_hint),
    INVALID_OUTER_ENDPOINT(R.string.issue_invalid_outer_endpoint, R.string.issue_invalid_outer_endpoint_hint),
    OUTER_TUNNEL_FAILED(R.string.issue_outer_tunnel_failed, R.string.issue_outer_tunnel_failed_hint),
    ENDPOINT_REQUIRED(R.string.issue_endpoint_required, R.string.issue_endpoint_required_hint),
    INVALID_ENDPOINT(R.string.issue_invalid_endpoint, R.string.issue_invalid_endpoint_hint),
    ENDPOINT_UNREACHABLE(R.string.issue_endpoint_unreachable, R.string.issue_endpoint_unreachable_hint),
    INVALID_SOCKS_PORT(R.string.issue_invalid_socks_port, R.string.issue_invalid_socks_port_hint),
    SOCKS_SETUP_FAILED(R.string.issue_socks_setup_failed, R.string.issue_socks_setup_failed_hint),
    LISTEN_PORT_BUSY(R.string.issue_listen_port_busy, R.string.issue_listen_port_busy_hint),
    LISTEN_FAILED(R.string.issue_listen_failed, R.string.issue_listen_failed_hint),
    ACCEPT_FAILED(R.string.issue_accept_failed, R.string.issue_accept_failed_hint),
    MASQUE_KEYS(R.string.issue_masque_keys, R.string.issue_masque_keys_hint),
    AMNEZIA_CONVERSION(R.string.issue_amnezia_conversion, R.string.issue_amnezia_conversion_hint),
    XRAY_INNER_AWG(R.string.issue_xray_inner_awg, R.string.issue_xray_inner_awg_hint),
    SING_BOX_PROTOCOL(R.string.issue_sing_box_protocol, R.string.issue_sing_box_protocol_hint),
    SING_BOX_DNS(R.string.issue_sing_box_dns, R.string.issue_sing_box_dns_hint),
    INVALID_CONFIG_FORMAT(R.string.issue_invalid_config_format, R.string.issue_invalid_config_format_hint),
    CONFIG_RENDER_FAILED(R.string.issue_config_render_failed, R.string.issue_config_render_failed_hint),
    REPORT_MISSING(R.string.issue_report_missing, R.string.issue_report_missing_hint),
    HISTORY_ACCOUNT_MISSING(R.string.issue_history_account_missing, R.string.issue_history_account_missing_hint),
    EXPORT_ENDPOINT_MISSING(R.string.issue_export_endpoint_missing, R.string.issue_export_endpoint_missing_hint),
    SAVE_FAILED(R.string.issue_save_failed, R.string.issue_save_failed_hint),
    SHARE_FAILED(R.string.issue_share_failed, R.string.issue_share_failed_hint),
    OPEN_FAILED(R.string.issue_open_failed, R.string.issue_open_failed_hint),
    CORE_UNAVAILABLE(R.string.issue_core_unavailable, R.string.issue_core_unavailable_hint),
    INVALID_REQUEST(R.string.issue_invalid_request, R.string.issue_invalid_request_hint),
    CORE_PANIC(R.string.issue_core_panic, R.string.issue_core_panic_hint),
    OPERATION_FAILED(R.string.issue_operation_failed, R.string.issue_operation_failed_hint),
    UPDATE_CHECK_FAILED(R.string.issue_update_check_failed, R.string.issue_update_check_failed_hint);

    companion object {
        private val byCode = entries.associateBy { it.name.lowercase(Locale.ROOT) }

        fun resolve(code: String?, reason: String? = null, operation: String = "", diagnostic: String? = null): AppIssue {
            byCode[reason]?.let { return it }
            return when (code) {
                "no_endpoints" -> when {
                    diagnostic?.startsWith("no MASQUE endpoint passed data") == true -> MASQUE_NO_DATA
                    diagnostic?.startsWith("no endpoint landed on ") == true -> INCLUDE_FILTER
                    diagnostic?.startsWith("every endpoint was excluded by ") == true -> EXCLUDE_FILTER
                    else -> NO_WORKING_ADDRESS
                }
                "invalid_port" -> if (operation == "socks") INVALID_SOCKS_PORT else INVALID_PORT
                "invalid_protocol" -> if (operation == "find-sni") SNI_PROTOCOL else INVALID_PROTOCOL
                "tunnel_setup_failed" -> SOCKS_SETUP_FAILED
                "invalid_payload", "unknown_operation" -> INVALID_REQUEST
                "unsupported_schema" -> CORE_UNAVAILABLE
                else -> byCode[code] ?: OPERATION_FAILED
            }
        }
    }
}

internal class AppIssueException(val issue: AppIssue, cause: Throwable? = null) : Exception(issue.name, cause)

internal fun Throwable?.appIssue(fallback: AppIssue): AppIssue = when (this) {
    is CancellationException -> throw this
    is AppIssueException -> issue
    is ClassNotFoundException, is LinkageError -> AppIssue.CORE_UNAVAILABLE
    else -> fallback
}

internal fun OperationState.failureIssue(): AppIssue? {
    if (errorCode == "canceled" || errorCode == null && errorMessage.isNullOrBlank()) return null
    return AppIssue.resolve(errorCode, errorReason, operation, errorMessage)
}
