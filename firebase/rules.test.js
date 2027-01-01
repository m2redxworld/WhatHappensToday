import { readFileSync } from 'node:fs';
import { after, before, beforeEach, test } from 'node:test';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import {
  collection, deleteDoc, doc, getDoc, getDocs, setDoc, Timestamp, updateDoc, writeBatch,
} from 'firebase/firestore';

const HOUR = 3_600_000;
const CODE = 'ABCD2345';
const milk = { name: 'Süt', quantity: '2 litre', isChecked: false, createdAt: 1 };
let env;

before(async () => {
  env = await initializeTestEnvironment({ projectId: 'demo-wht', firestore: { rules: readFileSync('firestore.rules', 'utf8') } });
});
after(() => env.cleanup());

const as = (uid) => env.authenticatedContext(uid).firestore();
const list = (db) => doc(db, 'lists/home');
const member = (db, uid) => doc(db, `lists/home/members/${uid}`);
const item = (db, id = 'milk') => doc(db, `lists/home/items/${id}`);
const invite = (db, code = CODE) => doc(db, `invites/${code}`);
const inHours = (hours) => Timestamp.fromMillis(Date.now() + hours * HOUR);

function start(db, uid, owner = uid) {
  const batch = writeBatch(db);
  batch.set(list(db), { owner, createdAt: 1 });
  batch.set(member(db, uid), { name: 'Ayşe', joinedAt: 1 });
  return batch.commit();
}
const join = (db, uid, code = CODE) => setDoc(member(db, uid), { name: 'Can', joinedAt: 2, code });

// Ayşe owns the list, Can has joined it, and Zeynep has nothing to do with it.
beforeEach(async () => {
  await env.clearFirestore();
  await start(as('ayse'), 'ayse');
  await setDoc(invite(as('ayse')), { listId: 'home', expiresAt: inHours(24) });
  await join(as('can'), 'can');
  await setDoc(item(as('ayse')), milk);
});

test('members share the items', async () => {
  await assertSucceeds(getDocs(collection(as('can'), 'lists/home/items')));
  await assertSucceeds(updateDoc(item(as('can')), { isChecked: true }));
  await assertSucceeds(setDoc(item(as('can'), 'bread'), { ...milk, name: 'Ekmek', quantity: null }));
  await assertSucceeds(deleteDoc(item(as('can'))));
});

test('others see and change nothing', async () => {
  for (const db of [as('zeynep'), env.unauthenticatedContext().firestore()]) {
    await assertFails(getDoc(list(db)));
    await assertFails(getDocs(collection(db, 'lists')));
    await assertFails(getDocs(collection(db, 'lists/home/items')));
    await assertFails(getDocs(collection(db, 'lists/home/members')));
    await assertFails(setDoc(item(db, 'x'), milk));
    await assertFails(deleteDoc(item(db)));
    await assertFails(deleteDoc(member(db, 'can')));
    await assertFails(getDocs(collection(db, 'invites')));
    await assertFails(setDoc(invite(db, 'ZZZZ2222'), { listId: 'home', expiresAt: inHours(1) }));
    await assertFails(deleteDoc(invite(db)));
  }
  await assertFails(getDoc(invite(env.unauthenticatedContext().firestore())));
});

test('joining takes a code that is valid and for this list', async () => {
  const zeynep = as('zeynep');
  await assertFails(setDoc(member(zeynep, 'zeynep'), { name: 'Zeynep', joinedAt: 1 }));
  await assertFails(join(zeynep, 'zeynep', 'WRNG2345'));
  await env.withSecurityRulesDisabled(async (context) => {
    await setDoc(invite(context.firestore(), 'LATE2345'), { listId: 'home', expiresAt: inHours(-1) });
    await setDoc(invite(context.firestore(), 'THER2345'), { listId: 'other', expiresAt: inHours(1) });
  });
  await assertFails(join(zeynep, 'zeynep', 'LATE2345'));
  await assertFails(join(zeynep, 'zeynep', 'THER2345'));
  await assertFails(join(zeynep, 'someone-else'));
  await assertSucceeds(join(zeynep, 'zeynep'));
  await assertSucceeds(getDoc(item(zeynep)));
});

test('nobody takes over a list by starting it again', async () => {
  await assertFails(start(as('zeynep'), 'zeynep'));
  await assertFails(updateDoc(list(as('can')), { owner: 'can' }));
  const db = as('zeynep');
  await assertFails(setDoc(doc(db, 'lists/new'), { owner: 'zeynep', createdAt: 1 }));
  await assertFails(setDoc(doc(db, 'lists/new'), { owner: 'ayse', createdAt: 1 }));
});

test('only the owner removes others, and anyone can leave', async () => {
  await assertFails(deleteDoc(member(as('can'), 'ayse')));
  await assertSucceeds(deleteDoc(member(as('ayse'), 'can')));
  await assertFails(getDoc(item(as('can'))));
  await assertSucceeds(join(as('can'), 'can'));
  // Joining again without having left.
  await assertSucceeds(join(as('can'), 'can'));

  const db = as('ayse');
  const batch = writeBatch(db);
  batch.delete(invite(db));
  batch.delete(member(db, 'can'));
  await assertSucceeds(batch.commit());
  await assertFails(join(as('can'), 'can'));

  await assertSucceeds(setDoc(invite(db), { listId: 'home', expiresAt: inHours(24) }));
  await assertSucceeds(join(as('can'), 'can'));
  await assertSucceeds(deleteDoc(member(as('can'), 'can')));
});

test('an owner who leaves hands the list over', async () => {
  const db = as('ayse');
  await assertFails(updateDoc(list(db), { owner: 'zeynep' }));
  const batch = writeBatch(db);
  batch.update(list(db), { owner: 'can' });
  batch.delete(member(db, 'ayse'));
  await assertSucceeds(batch.commit());
  await assertFails(getDoc(list(as('ayse'))));
  await assertSucceeds(getDoc(list(as('can'))));
});

test('the last one to leave takes everything along', async () => {
  const db = as('ayse');
  await assertFails(deleteDoc(list(as('can'))));
  await deleteDoc(member(db, 'can'));
  const batch = writeBatch(db);
  for (const gone of [item(db), invite(db), member(db, 'ayse'), list(db)]) batch.delete(gone);
  await assertSucceeds(batch.commit());
});

test('only what belongs there can be stored', async () => {
  const db = as('ayse');
  await assertFails(setDoc(item(db), { ...milk, name: '' }));
  await assertFails(setDoc(item(db), { ...milk, name: 'x'.repeat(101) }));
  await assertFails(setDoc(item(db), { ...milk, quantity: 'x'.repeat(41) }));
  await assertFails(setDoc(item(db), { ...milk, isChecked: 'yes' }));
  await assertFails(setDoc(item(db), { ...milk, extra: 1 }));
  await assertFails(setDoc(invite(db, 'short'), { listId: 'home', expiresAt: inHours(1) }));
  await assertFails(setDoc(invite(db, 'WXYZ2345'), { listId: 'home', expiresAt: inHours(48) }));
  await assertFails(updateDoc(invite(db), { expiresAt: inHours(1) }));
  await assertFails(setDoc(doc(db, 'other/x'), { a: 1 }));
});
