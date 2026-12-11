import Icon from './Icon';

export default function EmptyState({icon='records',title,children,action}){
  return <div className="empty-state"><span className="empty-state-icon"><Icon name={icon} size={22}/></span><div><h3>{title}</h3>{children&&<p>{children}</p>}{action}</div></div>;
}
