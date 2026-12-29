// @vitest-environment jsdom
import {afterEach,it,expect} from 'vitest';
import {cleanup,render,screen,within} from '@testing-library/react';
import HealthChatThread from './HealthChatThread';
afterEach(cleanup);
it('does not insert the latest summary as an earlier assistant message',()=>{
 render(<HealthChatThread messages={[{sender:'FARMER',body:'First observation'},{sender:'ASSISTANT',body:'First reply'},{sender:'FARMER',body:'Second observation'},{sender:'ASSISTANT',body:'Second reply'}]} initialReply="Latest summary"/>);
 const thread=within(screen.getByRole('log'));
 expect(thread.queryByText('Latest summary')).toBeNull();
 expect(thread.getByText('First reply')).toBeTruthy();
 expect(thread.getByText('Second reply')).toBeTruthy();
});
it('shows an initial result once if there is no persisted assistant response',()=>{
 render(<HealthChatThread messages={[{sender:'FARMER',body:'First observation'}]} initialReply="Summary"/>);
 expect(screen.getAllByText('Summary')).toHaveLength(1);
});

it('shows educational citations for the latest reply without claiming clinical approval',()=>{
  render(<HealthChatThread messages={[{sender:'ASSISTANT',body:'Earlier reply'},{sender:'FARMER',body:'Why?'},{sender:'ASSISTANT',body:'General information'}]} educationSources={[{title:'Veterinary reference',sourceUrl:'https://www.msdvetmanual.com/'}]}/>);
  expect(screen.getByText('Educational references (not approved treatment protocols)')).toBeTruthy();
  expect(screen.getByRole('link',{name:'Veterinary reference'}).getAttribute('href')).toBe('https://www.msdvetmanual.com/');
});
