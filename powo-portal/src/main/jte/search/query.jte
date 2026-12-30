@import java.util.List

@param List<String> terms

@if(terms.isEmpty())
*:*
@else
$unsafe{String.join(" AND ", terms)}
@endif
