@import java.util.List
@import org.powo.portal.search.SolrClause

@param List<List<SolrClause>> terms

@if(terms.isEmpty())
*:*
@else
@for(var i = 0; i < terms.size(); i++)
@if(i > 0) AND @endif
(@for(var j = 0; j < terms.get(i).size(); j++)@if(j > 0) OR @endif${terms.get(i).get(j).field()}:$unsafe{terms.get(i).get(j).expression()}@endfor)
@endfor
@endif
