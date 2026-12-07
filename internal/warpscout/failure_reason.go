package warpscout

type reasonError struct {
	reason string
	error
}

func (e *reasonError) Unwrap() error { return e.error }

func failureWithReason(reason string, err error) error {
	return &reasonError{reason: reason, error: err}
}

func missingIPReason(ipv6 bool) string {
	if ipv6 {
		return "no_ipv6"
	}
	return "no_ipv4"
}
