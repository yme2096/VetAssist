// Static hosts may serve this page for an unrecognized client-side route.
if(location.pathname!=='/')location.replace('/#va-route='+encodeURIComponent(location.pathname+location.search+location.hash));
